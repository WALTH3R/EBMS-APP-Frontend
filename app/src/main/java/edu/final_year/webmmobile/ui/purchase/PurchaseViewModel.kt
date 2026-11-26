package edu.final_year.webmmobile.ui.purchase

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.dto.CreatePurchaseRequest
import edu.final_year.webmmobile.data.remote.dto.ProductResponse
import edu.final_year.webmmobile.data.remote.dto.PurchaseItemRequest
import edu.final_year.webmmobile.data.remote.dto.PurchaseResponse
import edu.final_year.webmmobile.data.remote.dto.StockMovementType
import edu.final_year.webmmobile.data.remote.dto.SupplierResponse
import edu.final_year.webmmobile.data.remote.dto.isEntry
import edu.final_year.webmmobile.data.repository.InventoryRepository
import edu.final_year.webmmobile.data.repository.PurchaseRepository
import edu.final_year.webmmobile.data.repository.StoreRepository
import edu.final_year.webmmobile.data.repository.SupplierRepository
import edu.final_year.webmmobile.ui.inventory.FormState
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class PurchaseLineItem(
    val productId: String,
    val productName: String,
    val unitOfMeasurement: String,
    val quantityInput: String,
    val unitCostPriceInput: String
)

data class PurchaseUiState(
    val suppliers: List<SupplierResponse> = emptyList(),
    val products: List<ProductResponse> = emptyList(),
    val purchases: List<PurchaseResponse> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val storeCurrency: String = "",

    val selectedSupplierId: String? = null,
    val items: List<PurchaseLineItem> = emptyList(),
    val pendingProductId: String? = null,
    val pendingQuantityInput: String = "",
    val pendingUnitCostPriceInput: String = "",

    val movementType: StockMovementType = StockMovementType.EN,
    val invoiceRef: String = "",
    val notes: String = "",
    val purchaseDateInput: String = nowIso(),
    val importer: Boolean = false,
    val referenceDmc: String = "",
    val rubriqueTarifaire: String = "",
    val nombreParPaquet: String = "",
    val descriptionPaquet: String = "",

    val createdPurchase: PurchaseResponse? = null
)

private fun nowIso(): String = Instant.now().toString()

class PurchaseViewModel(
    private val purchaseRepository: PurchaseRepository,
    private val supplierRepository: SupplierRepository,
    private val inventoryRepository: InventoryRepository,
    private val storeRepository: StoreRepository,
    private val storeId: String
) : ViewModel() {

    var uiState by mutableStateOf(PurchaseUiState())
        private set

    var createState by mutableStateOf<FormState>(FormState.Idle)
        private set

    init {
        loadSuppliers()
        loadProducts()
        loadStoreDetails()
    }

    private fun loadSuppliers() {
        viewModelScope.launch {
            when (val result = supplierRepository.listSuppliers(storeId)) {
                is ApiResult.Success -> uiState = uiState.copy(suppliers = result.data)
                is ApiResult.Error -> uiState = uiState.copy(errorMessage = result.message)
            }
        }
    }

    private fun loadProducts() {
        viewModelScope.launch {
            when (val result = inventoryRepository.listProducts(storeId)) {
                is ApiResult.Success -> uiState = uiState.copy(products = result.data)
                is ApiResult.Error -> uiState = uiState.copy(errorMessage = result.message)
            }
        }
    }

    private fun loadStoreDetails() {
        viewModelScope.launch {
            val result = storeRepository.listStores()
            val store = (result as? ApiResult.Success)?.data?.find { it.id == storeId }
            if (store != null) {
                uiState = uiState.copy(storeCurrency = store.currency)
            }
        }
    }

    fun loadPurchases() {
        uiState = uiState.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            when (val result = purchaseRepository.listPurchases(storeId)) {
                is ApiResult.Success -> uiState = uiState.copy(purchases = result.data, isLoading = false)
                is ApiResult.Error -> uiState = uiState.copy(isLoading = false, errorMessage = result.message)
            }
        }
    }

    fun selectSupplier(supplierId: String?) {
        uiState = uiState.copy(selectedSupplierId = supplierId)
    }

    fun selectPendingProduct(product: ProductResponse?) {
        uiState = if (product == null) {
            uiState.copy(pendingProductId = null, pendingUnitCostPriceInput = "")
        } else {
            uiState.copy(
                pendingProductId = product.id,
                pendingUnitCostPriceInput = "%.2f".format(product.costPerUnit)
            )
        }
    }

    fun setPendingQuantityInput(value: String) { uiState = uiState.copy(pendingQuantityInput = value) }
    fun setPendingUnitCostPriceInput(value: String) { uiState = uiState.copy(pendingUnitCostPriceInput = value) }

    fun addPendingItem() {
        val state = uiState
        val productId = state.pendingProductId ?: return
        val product = state.products.find { it.id == productId } ?: return
        val quantity = state.pendingQuantityInput.toDoubleOrNull() ?: return
        val unitCostPrice = state.pendingUnitCostPriceInput.toDoubleOrNull() ?: return
        if (quantity <= 0 || unitCostPrice < 0) return

        val line = PurchaseLineItem(
            productId = product.id,
            productName = product.name,
            unitOfMeasurement = product.unitOfMeasurement,
            quantityInput = state.pendingQuantityInput,
            unitCostPriceInput = state.pendingUnitCostPriceInput
        )
        uiState = state.copy(
            items = state.items.filterNot { it.productId == productId } + line,
            pendingProductId = null,
            pendingQuantityInput = "",
            pendingUnitCostPriceInput = ""
        )
    }

    fun removeItem(productId: String) {
        uiState = uiState.copy(items = uiState.items.filterNot { it.productId == productId })
    }

    fun itemsSubtotal(): Double =
        uiState.items.sumOf { (it.quantityInput.toDoubleOrNull() ?: 0.0) * (it.unitCostPriceInput.toDoubleOrNull() ?: 0.0) }

    fun setMovementType(type: StockMovementType) {
        if (uiState.importer && type != StockMovementType.EN) return
        uiState = uiState.copy(movementType = type)
    }

    fun setImporter(value: Boolean) {
        // /AddStockMovementImporters/ only ever accepts item_movement_type=EN, same restriction
        // StockMovementService enforces server-side for the movements this purchase generates.
        uiState = uiState.copy(importer = value, movementType = if (value) StockMovementType.EN else uiState.movementType)
    }

    fun setInvoiceRef(value: String) { uiState = uiState.copy(invoiceRef = value) }
    fun setNotes(value: String) { uiState = uiState.copy(notes = value) }
    fun setReferenceDmc(value: String) { uiState = uiState.copy(referenceDmc = value) }
    fun setRubriqueTarifaire(value: String) { uiState = uiState.copy(rubriqueTarifaire = value) }
    fun setNombreParPaquet(value: String) { uiState = uiState.copy(nombreParPaquet = value) }
    fun setDescriptionPaquet(value: String) { uiState = uiState.copy(descriptionPaquet = value) }

    fun setPurchaseDate(date: LocalDate) {
        val time = runCatching { Instant.parse(uiState.purchaseDateInput).atZone(ZoneId.systemDefault()).toLocalTime() }
            .getOrDefault(LocalTime.now())
        uiState = uiState.copy(
            purchaseDateInput = date.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toString()
        )
    }

    fun isFormValid(): Boolean {
        val state = uiState
        if (state.items.isEmpty()) return false
        if (!StockMovementType.entries.filter { it.isEntry }.contains(state.movementType)) return false
        if (state.importer) {
            return state.referenceDmc.isNotBlank() &&
                state.rubriqueTarifaire.isNotBlank() &&
                state.nombreParPaquet.isNotBlank() &&
                state.descriptionPaquet.isNotBlank()
        }
        return true
    }

    fun submitPurchase() {
        if (!isFormValid()) return
        val state = uiState
        val request = CreatePurchaseRequest(
            supplierId = state.selectedSupplierId,
            items = state.items.map {
                PurchaseItemRequest(
                    productId = it.productId,
                    quantity = it.quantityInput.toDouble(),
                    unitCostPrice = it.unitCostPriceInput.toDouble()
                )
            },
            movementType = state.movementType,
            invoiceRef = state.invoiceRef.trim().takeIf { it.isNotBlank() },
            notes = state.notes.trim().takeIf { it.isNotBlank() },
            purchaseDate = state.purchaseDateInput,
            importer = state.importer,
            referenceDmc = state.referenceDmc.trim().takeIf { it.isNotBlank() },
            rubriqueTarifaire = state.rubriqueTarifaire.trim().takeIf { it.isNotBlank() },
            nombreParPaquet = state.nombreParPaquet.trim().takeIf { it.isNotBlank() },
            descriptionPaquet = state.descriptionPaquet.trim().takeIf { it.isNotBlank() }
        )
        createState = FormState.Loading
        viewModelScope.launch {
            when (val result = purchaseRepository.createPurchase(storeId, request)) {
                is ApiResult.Success -> {
                    createState = FormState.Idle
                    uiState = uiState.copy(
                        createdPurchase = result.data,
                        purchases = listOf(result.data) + uiState.purchases
                    )
                }
                is ApiResult.Error -> createState = FormState.Error(result.message)
            }
        }
    }

    fun resetCreateFlow() {
        createState = FormState.Idle
        uiState = uiState.copy(
            selectedSupplierId = null,
            items = emptyList(),
            pendingProductId = null,
            pendingQuantityInput = "",
            pendingUnitCostPriceInput = "",
            movementType = StockMovementType.EN,
            invoiceRef = "",
            notes = "",
            purchaseDateInput = nowIso(),
            importer = false,
            referenceDmc = "",
            rubriqueTarifaire = "",
            nombreParPaquet = "",
            descriptionPaquet = "",
            createdPurchase = null
        )
    }
}

class PurchaseViewModelFactory(
    private val purchaseRepository: PurchaseRepository,
    private val supplierRepository: SupplierRepository,
    private val inventoryRepository: InventoryRepository,
    private val storeRepository: StoreRepository,
    private val storeId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return PurchaseViewModel(purchaseRepository, supplierRepository, inventoryRepository, storeRepository, storeId) as T
    }
}
