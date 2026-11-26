package edu.final_year.webmmobile.ui.stockmovement

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.dto.CreateStockMovementRequest
import edu.final_year.webmmobile.data.remote.dto.ProductResponse
import edu.final_year.webmmobile.data.remote.dto.StockMovementResponse
import edu.final_year.webmmobile.data.remote.dto.StockMovementType
import edu.final_year.webmmobile.data.repository.InventoryRepository
import edu.final_year.webmmobile.data.repository.StockMovementRepository
import edu.final_year.webmmobile.data.repository.StoreRepository
import edu.final_year.webmmobile.ui.inventory.FormState
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class StockMovementUiState(
    val products: List<ProductResponse> = emptyList(),
    val movements: List<StockMovementResponse> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val storeCurrency: String = "",

    val selectedProductId: String? = null,
    val systemOrDeviceId: String = "",
    val itemCode: String = "",
    val itemDesignation: String = "",
    val itemQuantityInput: String = "",
    val itemMeasurementUnit: String = "",
    val itemCostPriceInput: String = "",
    val itemCostPriceCurrency: String = "BIF",
    val movementType: StockMovementType = StockMovementType.EN,
    val movementInvoiceRef: String = "",
    val movementDescription: String = "",
    val movementDateInput: String = nowIso(),
    val importer: Boolean = false,
    val referenceDmc: String = "",
    val rubriqueTarifaire: String = "",
    val nombreParPaquet: String = "",
    val descriptionPaquet: String = "",

    val createdMovement: StockMovementResponse? = null
)

private fun nowIso(): String = Instant.now().toString()

class StockMovementViewModel(
    private val stockMovementRepository: StockMovementRepository,
    private val inventoryRepository: InventoryRepository,
    private val storeRepository: StoreRepository,
    private val storeId: String
) : ViewModel() {

    var uiState by mutableStateOf(StockMovementUiState())
        private set

    var createState by mutableStateOf<FormState>(FormState.Idle)
        private set

    init {
        loadProducts()
        loadStoreDetails()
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
                uiState = uiState.copy(
                    storeCurrency = store.currency,
                    itemCostPriceCurrency = store.currency.ifBlank { uiState.itemCostPriceCurrency },
                    // Per OBR's spec, the "system" identifier is the one issued with a password to
                    // log into OBR - i.e. the store's own OBR username, not a device serial.
                    systemOrDeviceId = uiState.systemOrDeviceId.ifBlank { store.obrUsername.orEmpty() }
                )
            }
        }
    }

    fun loadMovements() {
        uiState = uiState.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            when (val result = stockMovementRepository.listStockMovements(storeId)) {
                is ApiResult.Success -> uiState = uiState.copy(movements = result.data, isLoading = false)
                is ApiResult.Error -> uiState = uiState.copy(isLoading = false, errorMessage = result.message)
            }
        }
    }

    fun selectProduct(product: ProductResponse?) {
        uiState = if (product == null) {
            uiState.copy(selectedProductId = null)
        } else {
            uiState.copy(
                selectedProductId = product.id,
                itemDesignation = product.name,
                itemMeasurementUnit = product.unitOfMeasurement,
                itemCostPriceInput = "%.2f".format(product.costPerUnit)
            )
        }
    }

    fun setSystemOrDeviceId(value: String) { uiState = uiState.copy(systemOrDeviceId = value) }
    fun setItemCode(value: String) { uiState = uiState.copy(itemCode = value) }
    fun setItemDesignation(value: String) { uiState = uiState.copy(itemDesignation = value) }
    fun setItemQuantityInput(value: String) { uiState = uiState.copy(itemQuantityInput = value) }
    fun setItemMeasurementUnit(value: String) { uiState = uiState.copy(itemMeasurementUnit = value) }
    fun setItemCostPriceInput(value: String) { uiState = uiState.copy(itemCostPriceInput = value) }
    fun setItemCostPriceCurrency(value: String) { uiState = uiState.copy(itemCostPriceCurrency = value) }
    fun setMovementInvoiceRef(value: String) { uiState = uiState.copy(movementInvoiceRef = value) }
    fun setMovementDescription(value: String) { uiState = uiState.copy(movementDescription = value) }

    fun setMovementType(type: StockMovementType) {
        if (uiState.importer && type != StockMovementType.EN) return
        uiState = uiState.copy(movementType = type)
    }

    fun setImporter(value: Boolean) {
        // /AddStockMovementImporters/ only ever accepts item_movement_type=EN, same restriction
        // StockMovementService enforces server-side.
        uiState = uiState.copy(importer = value, movementType = if (value) StockMovementType.EN else uiState.movementType)
    }

    fun setReferenceDmc(value: String) { uiState = uiState.copy(referenceDmc = value) }
    fun setRubriqueTarifaire(value: String) { uiState = uiState.copy(rubriqueTarifaire = value) }
    fun setNombreParPaquet(value: String) { uiState = uiState.copy(nombreParPaquet = value) }
    fun setDescriptionPaquet(value: String) { uiState = uiState.copy(descriptionPaquet = value) }

    fun setMovementDate(date: LocalDate) {
        val time = runCatching { Instant.parse(uiState.movementDateInput).atZone(ZoneId.systemDefault()).toLocalTime() }
            .getOrDefault(LocalTime.now())
        uiState = uiState.copy(
            movementDateInput = date.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toString()
        )
    }

    fun isFormValid(): Boolean {
        val state = uiState
        val quantity = state.itemQuantityInput.toDoubleOrNull()
        val costPrice = state.itemCostPriceInput.toDoubleOrNull()
        val baseValid = state.systemOrDeviceId.isNotBlank() &&
            state.itemCode.isNotBlank() &&
            state.itemDesignation.isNotBlank() &&
            state.itemMeasurementUnit.isNotBlank() &&
            quantity != null && quantity > 0 &&
            costPrice != null && costPrice >= 0 &&
            state.itemCostPriceCurrency.isNotBlank() &&
            state.movementDateInput.isNotBlank()
        if (!baseValid) return false
        if (state.importer) {
            return state.referenceDmc.isNotBlank() &&
                state.rubriqueTarifaire.isNotBlank() &&
                state.nombreParPaquet.isNotBlank() &&
                state.descriptionPaquet.isNotBlank()
        }
        return true
    }

    fun createStockMovement() {
        if (!isFormValid()) return
        val state = uiState
        val request = CreateStockMovementRequest(
            systemOrDeviceId = state.systemOrDeviceId.trim(),
            itemCode = state.itemCode.trim(),
            itemDesignation = state.itemDesignation.trim(),
            itemQuantity = state.itemQuantityInput.toDouble(),
            itemMeasurementUnit = state.itemMeasurementUnit.trim(),
            itemCostPrice = state.itemCostPriceInput.toDouble(),
            itemCostPriceCurrency = state.itemCostPriceCurrency.trim(),
            movementType = state.movementType,
            movementInvoiceRef = state.movementInvoiceRef.trim().takeIf { it.isNotBlank() },
            movementDescription = state.movementDescription.trim().takeIf { it.isNotBlank() },
            movementDate = state.movementDateInput,
            importer = state.importer,
            referenceDmc = state.referenceDmc.trim().takeIf { it.isNotBlank() },
            rubriqueTarifaire = state.rubriqueTarifaire.trim().takeIf { it.isNotBlank() },
            nombreParPaquet = state.nombreParPaquet.trim().takeIf { it.isNotBlank() },
            descriptionPaquet = state.descriptionPaquet.trim().takeIf { it.isNotBlank() }
        )
        createState = FormState.Loading
        viewModelScope.launch {
            when (val result = stockMovementRepository.createStockMovement(storeId, request)) {
                is ApiResult.Success -> {
                    createState = FormState.Idle
                    uiState = uiState.copy(
                        createdMovement = result.data,
                        movements = listOf(result.data) + uiState.movements
                    )
                }
                is ApiResult.Error -> createState = FormState.Error(result.message)
            }
        }
    }

    fun resetCreateFlow() {
        createState = FormState.Idle
        uiState = uiState.copy(
            selectedProductId = null,
            itemCode = "",
            itemDesignation = "",
            itemQuantityInput = "",
            itemMeasurementUnit = "",
            itemCostPriceInput = "",
            movementType = StockMovementType.EN,
            movementInvoiceRef = "",
            movementDescription = "",
            movementDateInput = nowIso(),
            importer = false,
            referenceDmc = "",
            rubriqueTarifaire = "",
            nombreParPaquet = "",
            descriptionPaquet = "",
            createdMovement = null
        )
    }
}

class StockMovementViewModelFactory(
    private val stockMovementRepository: StockMovementRepository,
    private val inventoryRepository: InventoryRepository,
    private val storeRepository: StoreRepository,
    private val storeId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return StockMovementViewModel(stockMovementRepository, inventoryRepository, storeRepository, storeId) as T
    }
}
