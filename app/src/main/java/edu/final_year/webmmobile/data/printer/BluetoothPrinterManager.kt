package edu.final_year.webmmobile.data.printer

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

/**
 * Talks to a Bluetooth Classic SPP thermal printer (the kind cheap 58mm receipt printers,
 * including the MP210, use). No BLE here — these printers are RFCOMM serial ports.
 */
class BluetoothPrinterManager(private val context: Context) {

    private val adapter: BluetoothAdapter? by lazy {
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    }

    fun isSupported(): Boolean = adapter != null

    fun isEnabled(): Boolean = adapter?.isEnabled == true

    /** The permissions this manager needs at runtime, for the caller to request. */
    fun requiredPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(android.Manifest.permission.BLUETOOTH_SCAN, android.Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION)
        }

    fun hasPermissions(): Boolean =
        requiredPermissions().all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

    @SuppressLint("MissingPermission")
    fun pairedDevices(): List<PrinterDevice> {
        if (!hasPermissions()) return emptyList()
        return adapter?.bondedDevices.orEmpty().map {
            PrinterDevice(name = it.name ?: it.address, address = it.address, bonded = true)
        }
    }

    /**
     * Starts Classic Bluetooth discovery. Returns a handle to call to stop listening and
     * unregister the receiver; always call it (e.g. from onDispose) to avoid leaking it.
     */
    @SuppressLint("MissingPermission")
    fun discover(onDeviceFound: (PrinterDevice) -> Unit, onFinished: () -> Unit): () -> Unit {
        val bluetoothAdapter = adapter
        if (!hasPermissions() || bluetoothAdapter == null) {
            onFinished()
            return {}
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                when (intent.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        val device = if (Build.VERSION.SDK_INT >= 33) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }
                        device ?: return
                        onDeviceFound(PrinterDevice(name = device.name ?: device.address, address = device.address, bonded = false))
                    }
                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> onFinished()
                }
            }
        }
        context.registerReceiver(receiver, IntentFilter(BluetoothDevice.ACTION_FOUND))
        context.registerReceiver(receiver, IntentFilter(BluetoothAdapter.ACTION_DISCOVERY_FINISHED))

        if (bluetoothAdapter.isDiscovering) bluetoothAdapter.cancelDiscovery()
        bluetoothAdapter.startDiscovery()

        return {
            runCatching { bluetoothAdapter.cancelDiscovery() }
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun print(address: String, data: ByteArray): Result<Unit> = withContext(Dispatchers.IO) {
        val bluetoothAdapter = adapter ?: return@withContext Result.failure(IllegalStateException("No Bluetooth adapter on this device."))
        if (!hasPermissions()) return@withContext Result.failure(SecurityException("Bluetooth permission not granted."))

        val device = runCatching { bluetoothAdapter.getRemoteDevice(address) }.getOrNull()
            ?: return@withContext Result.failure(IllegalArgumentException("Unknown printer address: $address"))

        if (bluetoothAdapter.isDiscovering) bluetoothAdapter.cancelDiscovery()

        val socket = connectWithFallback(device)
            ?: return@withContext Result.failure(IllegalStateException("Could not open a connection to this printer."))
        try {
            // The RFCOMM socket reports connected before the printer's UART bridge is actually
            // listening; data sent immediately gets dropped/misread, garbling the start of the print.
            Thread.sleep(300)
            writeInChunks(socket.outputStream, data)
            // Cheap printer firmwares need a beat to drain their buffer before the link drops.
            Thread.sleep(400)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { socket.close() }
        }
    }

    /**
     * Cheap printer clones have a tiny onboard buffer; pushing the whole payload in one burst
     * overruns it and the printer desyncs, echoing raw bytes as garbage characters. Writing in
     * small, paced chunks keeps it caught up.
     */
    private fun writeInChunks(stream: java.io.OutputStream, data: ByteArray) {
        val chunkSize = 128
        var offset = 0
        while (offset < data.size) {
            val length = minOf(chunkSize, data.size - offset)
            stream.write(data, offset, length)
            stream.flush()
            Thread.sleep(15)
            offset += length
        }
    }

    /**
     * Standard SPP-by-UUID first; many clone printers don't expose a proper SDP record, so their
     * connect() times out or throws even though the device is right there. Fall back to the
     * hidden channel-1 constructor every Android BT stack still supports in that case.
     */
    @SuppressLint("MissingPermission")
    private fun connectWithFallback(device: BluetoothDevice): BluetoothSocket? {
        runCatching {
            val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket.connect()
            return socket
        }
        runCatching {
            val socket = createInsecureRfcommSocket(device)
            socket.connect()
            return socket
        }
        return null
    }

    private fun createInsecureRfcommSocket(device: BluetoothDevice): BluetoothSocket {
        val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
        return method.invoke(device, 1) as BluetoothSocket
    }
}
