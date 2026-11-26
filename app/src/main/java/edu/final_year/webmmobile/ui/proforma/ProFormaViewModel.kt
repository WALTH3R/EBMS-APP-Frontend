package edu.final_year.webmmobile.ui.proforma

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.dto.CategoryResponse
import edu.final_year.webmmobile.data.remote.dto.ClientResponse
import edu.final_year.webmmobile.data.remote.dto.CreateProFormaRequest
import edu.final_year.webmmobile.data.remote.dto.PaymentRequest
import edu.final_year.webmmobile.data.remote.dto.ProFormaResponse
import edu.final_year.webmmobile.data.remote.dto.ProductResponse
import edu.final_year.webmmobile.data.remote.dto.SaleItemRequest
import edu.final_year.webmmobile.data.remote.dto.TvaResponse
import edu.final_year.webmmobile.data.repository.ClientRepository
import edu.final_year.webmmobile.data.repository.InventoryRepository
import edu.final_year.webmmobile.data.repository.ProFormaRepository
import edu.final_year.webmmobile.data.repository.StoreRepository
import edu.final_year.webmmobile.ui.inventory.FormState
import kotlinx.coroutines.launch
import java.io.File

data class ProFormaUiState(
    val products: List<ProductResponse> = emptyList(),
    val categories: List<CategoryResponse> = emptyList(),
    val clients: List<ClientResponse> = emptyList(),
    val tvaOptions: List<TvaResponse> = emptyList(),
    val cart: Map<String, Int> = emptyMap(),
    val selectedClientId: String? = null,
    val validUntilInput: String = "",
    val notesInput: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val proFormas: List<ProFormaResponse> = emptyList(),
    val storeNif: String = "",
    val storeCurrency: String = "",
    val createdProForma: ProFormaResponse? = null,
    // The pro forma currently open in the full-detail viewer, or null when it's closed.
    val viewingProForma: ProFormaResponse? = null
)

class ProFormaViewModel(
    private val proFormaRepository: ProFormaRepository,
    private val inventoryRepository: InventoryRepository,
    private val clientRepository: ClientRepository,
    private val storeRepository: StoreRepository,
    private val storeId: String
) : ViewModel() {

    var uiState by mutableStateOf(ProFormaUiState())
        private set

    var createState by mutableStateOf<FormState>(FormState.Idle)
        private set

    var cancelState by mutableStateOf<FormState>(FormState.Idle)
        private set

    var convertState by mutableStateOf<FormState>(FormState.Idle)
        private set

    init {
        loadCreateData()
        loadStoreDetails()
    }

    private fun loadCreateData() {
        uiState = uiState.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            val productsResult = inventoryRepository.listProducts(storeId)
            val categoriesResult = inventoryRepository.listCategories(storeId)
            val clientsResult = clientRepository.listClients(storeId)
            val tvaResult = inventoryRepository.listTva()

            val error = (productsResult as? ApiResult.Error)?.message
                ?: (categoriesResult as? ApiResult.Error)?.message
                ?: (clientsResult as? ApiResult.Error)?.message
                ?: (tvaResult as? ApiResult.Error)?.message

            uiState = uiState.copy(
                products = (productsResult as? ApiResult.Success)?.data ?: uiState.products,
                categories = (categoriesResult as? ApiResult.Success)?.data ?: uiState.categories,
                clients = (clientsResult as? ApiResult.Success)?.data ?: uiState.clients,
                tvaOptions = (tvaResult as? ApiResult.Success)?.data ?: uiState.tvaOptions,
                isLoading = false,
                errorMessage = error
            )
        }
    }

    private fun loadStoreDetails() {
        viewModelScope.launch {
            val result = storeRepository.listStores()
            val store = (result as? ApiResult.Success)?.data?.find { it.id == storeId }
            if (store != null) {
                uiState = uiState.copy(storeNif = store.nif, storeCurrency = store.currency)
            }
        }
    }

    // Mirrors SaleViewModel's cart math so the previewed total matches what createProForma will send.
    fun cartSubtotal(): Double =
        uiState.cart.entries.sumOf { (productId, quantity) ->
            val price = uiState.products.find { it.id == productId }?.sellPricePerUnit ?: 0.0
            price * quantity
        }

    fun cartTax(): Double =
        uiState.cart.entries.sumOf { (productId, quantity) ->
            val product = uiState.products.find { it.id == productId }
            val price = product?.sellPricePerUnit ?: 0.0
            val rate = uiState.tvaOptions.find { it.id == product?.tvaId }?.rate ?: 0.0
            price * quantity * (rate / 100.0)
        }

    fun cartTotal(): Double = cartSubtotal() + cartTax()

    fun cartItemCount(): Int = uiState.cart.values.sum()

    fun setQuantity(productId: String, quantity: Int) {
        val cart = uiState.cart.toMutableMap()
        if (quantity <= 0) cart.remove(productId) else cart[productId] = quantity
        uiState = uiState.copy(cart = cart)
    }

    fun incrementItem(productId: String) {
        setQuantity(productId, (uiState.cart[productId] ?: 0) + 1)
    }

    fun decrementItem(productId: String) {
        setQuantity(productId, (uiState.cart[productId] ?: 0) - 1)
    }

    fun selectClient(clientId: String?) {
        uiState = uiState.copy(selectedClientId = clientId)
    }

    fun setValidUntilInput(value: String) {
        uiState = uiState.copy(validUntilInput = value)
    }

    fun setNotesInput(value: String) {
        uiState = uiState.copy(notesInput = value)
    }

    fun createProForma() {
        if (uiState.cart.isEmpty() || uiState.validUntilInput.isBlank()) return
        val request = CreateProFormaRequest(
            clientId = uiState.selectedClientId,
            items = uiState.cart.map { (productId, quantity) -> SaleItemRequest(productId, quantity) },
            validUntil = uiState.validUntilInput,
            notes = uiState.notesInput.takeIf { it.isNotBlank() }
        )
        createState = FormState.Loading
        viewModelScope.launch {
            when (val result = proFormaRepository.createProForma(storeId, request)) {
                is ApiResult.Success -> {
                    createState = FormState.Idle
                    uiState = uiState.copy(createdProForma = result.data, cart = emptyMap())
                }
                is ApiResult.Error -> createState = FormState.Error(result.message)
            }
        }
    }

    fun resetCreateFlow() {
        createState = FormState.Idle
        uiState = uiState.copy(
            cart = emptyMap(),
            selectedClientId = null,
            validUntilInput = "",
            notesInput = "",
            createdProForma = null
        )
    }

    fun loadProFormas() {
        uiState = uiState.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            when (val result = proFormaRepository.listProFormas(storeId)) {
                is ApiResult.Success -> uiState = uiState.copy(proFormas = result.data, isLoading = false)
                is ApiResult.Error -> uiState = uiState.copy(isLoading = false, errorMessage = result.message)
            }
        }
    }

    fun viewProForma(proForma: ProFormaResponse) {
        uiState = uiState.copy(viewingProForma = proForma)
    }

    fun closeProFormaViewer() {
        uiState = uiState.copy(viewingProForma = null)
    }

    suspend fun downloadReceiptPdf(proFormaId: String, cacheDir: File): ApiResult<File> =
        proFormaRepository.downloadReceipt(storeId, proFormaId, cacheDir)

    // Keeps every copy of a pro forma (the list, the open viewer) in sync after an action that
    // mutates it server-side, so the UI never shows a stale status.
    private fun replaceProForma(updated: ProFormaResponse) {
        uiState = uiState.copy(
            proFormas = uiState.proFormas.map { if (it.id == updated.id) updated else it },
            viewingProForma = if (uiState.viewingProForma?.id == updated.id) updated else uiState.viewingProForma
        )
    }

    fun cancelProForma(proFormaId: String, reason: String?) {
        cancelState = FormState.Loading
        viewModelScope.launch {
            when (val result = proFormaRepository.cancelProForma(storeId, proFormaId, reason)) {
                is ApiResult.Success -> {
                    cancelState = FormState.Idle
                    replaceProForma(result.data)
                }
                is ApiResult.Error -> cancelState = FormState.Error(result.message)
            }
        }
    }

    fun resetCancelState() {
        cancelState = FormState.Idle
    }

    fun convertProForma(proFormaId: String, payment: PaymentRequest) {
        convertState = FormState.Loading
        viewModelScope.launch {
            when (val result = proFormaRepository.convertProForma(storeId, proFormaId, payment)) {
                is ApiResult.Success -> {
                    convertState = FormState.Idle
                    replaceProForma(result.data)
                }
                is ApiResult.Error -> convertState = FormState.Error(result.message)
            }
        }
    }

    fun resetConvertState() {
        convertState = FormState.Idle
    }
}

class ProFormaViewModelFactory(
    private val proFormaRepository: ProFormaRepository,
    private val inventoryRepository: InventoryRepository,
    private val clientRepository: ClientRepository,
    private val storeRepository: StoreRepository,
    private val storeId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return ProFormaViewModel(proFormaRepository, inventoryRepository, clientRepository, storeRepository, storeId) as T
    }
}
