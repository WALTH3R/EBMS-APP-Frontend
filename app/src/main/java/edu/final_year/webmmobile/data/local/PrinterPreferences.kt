package edu.final_year.webmmobile.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import edu.final_year.webmmobile.data.printer.PrinterDevice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.printerDataStore by preferencesDataStore(name = "printer_prefs")

/** Remembers the thermal printer the user picked in Settings so every print reuses it. */
class PrinterPreferences(private val context: Context) {

    private companion object {
        val PRINTER_NAME = stringPreferencesKey("printer_name")
        val PRINTER_ADDRESS = stringPreferencesKey("printer_address")
    }

    val savedPrinter: Flow<PrinterDevice?> = context.printerDataStore.data.map { prefs ->
        val address = prefs[PRINTER_ADDRESS] ?: return@map null
        PrinterDevice(name = prefs[PRINTER_NAME] ?: address, address = address, bonded = true)
    }

    suspend fun save(device: PrinterDevice) {
        context.printerDataStore.edit { prefs ->
            prefs[PRINTER_NAME] = device.name
            prefs[PRINTER_ADDRESS] = device.address
        }
    }

    suspend fun clear() {
        context.printerDataStore.edit { it.clear() }
    }
}
