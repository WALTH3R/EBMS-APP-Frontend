package edu.final_year.webmmobile.ui.sale

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import edu.final_year.webmmobile.data.ApiResult
import edu.final_year.webmmobile.data.remote.dto.CategoryResponse
import edu.final_year.webmmobile.data.remote.dto.ClientResponse
import edu.final_year.webmmobile.data.remote.dto.CreateSaleRequest
import edu.final_year.webmmobile.data.remote.dto.CreditNoteItemRequest
import edu.final_year.webmmobile.data.remote.dto.PaymentMethod
import edu.final_year.webmmobile.data.remote.dto.PaymentRequest
import edu.final_year.webmmobile.data.remote.dto.ProductResponse
import edu.final_year.webmmobile.data.remote.dto.SaleItemRequest
import edu.final_year.webmmobile.data.remote.dto.SaleResponse
import edu.final_year.webmmobile.data.remote.dto.TvaResponse
import edu.final_year.webmmobile.data.repository.ClientRepository
import edu.final_year.webmmobile.data.repository.InventoryRepository
import edu.final_year.webmmobile.data.repository.SaleRepository
import edu.final_year.webmmobile.data.repository.StoreRepository
import edu.final_year.webmmobile.ui.inventory.FormState
import kotlinx.coroutines.launch
import java.io.File

data class SaleUiState(
    val products: List<ProductResponse> = emptyList(),
    val categories: List<CategoryResponse> = emptyList(),
    val clients: List<ClientResponse> = emptyList(),
    val tvaOptions: List<TvaResponse> = emptyList(),
    val cart: Map<String, Int> = emptyMap(),
    val selectedClientId: String? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val paymentAmountInput: String = "",
    val paymentReferenceInput: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val completedSale: SaleResponse? = null,
    val sales: List<SaleResponse> = emptyList(),
    val storeNif: String = "",
    val storeCurrency: String = "",
    // The sale currently open in the full-detail receipt viewer, or null when it's closed.
    val viewingSale: SaleResponse? = null
)

class SaleViewModel(
    private val saleRepository: SaleRepository,
    private val inventoryRepository: InventoryRepository,
    private val clientRepository: ClientRepository,
    private val storeRepository: StoreRepository,
    private val storeId: String
) : ViewModel() {

    var uiState by mutableStateOf(SaleUiState())
        private set

    var formState by mutableStateOf<FormState>(FormState.Idle)
        private set

    var cancelState by mutableStateOf<FormState>(FormState.Idle)
        private set

    var retryState by mutableStateOf<FormState>(FormState.Idle)
        private set

    var retryingSaleId by mutableStateOf<String?>(null)
        private set

    var creditNoteState by mutableStateOf<FormState>(FormState.Idle)
        private set

    var discountState by mutableStateOf<FormState>(FormState.Idle)
        private set

    init {
        loadCartData()
        loadStoreDetails()
    }

    private fun loadCartData() {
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

    // Mirrors the backend's SaleService line math (subtotal + TVA per line) so the prefilled
    // payment amount is never short of what createSale will actually require.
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

    fun clearCart() {
        uiState = uiState.copy(cart = emptyMap(), selectedClientId = null)
    }

    fun selectClient(clientId: String?) {
        uiState = uiState.copy(selectedClientId = clientId)
    }

    fun setPaymentMethod(method: PaymentMethod) {
        uiState = uiState.copy(paymentMethod = method)
    }

    fun setPaymentAmountInput(value: String) {
        uiState = uiState.copy(paymentAmountInput = value)
    }

    fun setPaymentReferenceInput(value: String) {
        uiState = uiState.copy(paymentReferenceInput = value)
    }

    fun prefillPaymentAmount() {
        uiState = uiState.copy(paymentAmountInput = "%.2f".format(cartTotal()))
    }

    fun submitSale() {
        val amount = uiState.paymentAmountInput.toDoubleOrNull() ?: return
        val request = CreateSaleRequest(
            clientId = uiState.selectedClientId,
            items = uiState.cart.map { (productId, quantity) -> SaleItemRequest(productId, quantity) },
            payment = PaymentRequest(
                method = uiState.paymentMethod.name,
                amount = amount,
                reference = uiState.paymentReferenceInput.takeIf { it.isNotBlank() }
            )
        )
        formState = FormState.Loading
        viewModelScope.launch {
            when (val result = saleRepository.createSale(storeId, request)) {
                is ApiResult.Success -> {
                    formState = FormState.Idle
                    uiState = uiState.copy(completedSale = result.data, cart = emptyMap())
                }
                is ApiResult.Error -> formState = FormState.Error(result.message)
            }
        }
    }

    fun resetSaleFlow() {
        formState = FormState.Idle
        uiState = uiState.copy(
            cart = emptyMap(),
            selectedClientId = null,
            paymentMethod = PaymentMethod.CASH,
            paymentAmountInput = "",
            paymentReferenceInput = "",
            completedSale = null
        )
    }

    fun loadSales() {
        uiState = uiState.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            when (val result = saleRepository.listSales(storeId)) {
                is ApiResult.Success -> uiState = uiState.copy(sales = result.data, isLoading = false)
                is ApiResult.Error -> uiState = uiState.copy(isLoading = false, errorMessage = result.message)
            }
        }
    }

    fun viewReceipt(sale: SaleResponse) {
        uiState = uiState.copy(viewingSale = sale)
    }

    fun closeReceiptViewer() {
        uiState = uiState.copy(viewingSale = null)
    }

    suspend fun downloadReceiptPdf(saleId: String, cacheDir: File): ApiResult<File> =
        saleRepository.downloadReceipt(storeId, saleId, cacheDir)

    suspend fun downloadCreditNoteReceiptPdf(saleId: String, cacheDir: File): ApiResult<File> =
        saleRepository.downloadCreditNoteReceipt(storeId, saleId, cacheDir)

    // Keeps every copy of a sale (the list, the open viewer, a just-completed sale) in sync after
    // an action that mutates it server-side, so the UI never shows a stale version of it.
    private fun replaceSale(updated: SaleResponse) {
        uiState = uiState.copy(
            sales = uiState.sales.map { if (it.id == updated.id) updated else it },
            viewingSale = if (uiState.viewingSale?.id == updated.id) updated else uiState.viewingSale,
            completedSale = if (uiState.completedSale?.id == updated.id) updated else uiState.completedSale
        )
    }

    fun cancelObrSubmission(saleId: String, motif: String?) {
        cancelState = FormState.Loading
        viewModelScope.launch {
            when (val result = saleRepository.cancelObrSubmission(storeId, saleId, motif)) {
                is ApiResult.Success -> {
                    cancelState = FormState.Idle
                    replaceSale(result.data)
                }
                is ApiResult.Error -> cancelState = FormState.Error(result.message)
            }
        }
    }

    fun resetCancelState() {
        cancelState = FormState.Idle
    }

    fun retrySubmission(saleId: String) {
        retryingSaleId = saleId
        retryState = FormState.Loading
        viewModelScope.launch {
            when (val result = saleRepository.submitToObr(storeId, saleId)) {
                is ApiResult.Success -> {
                    retryState = FormState.Idle
                    retryingSaleId = null
                    replaceSale(result.data)
                }
                is ApiResult.Error -> {
                    retryState = FormState.Error(result.message)
                    retryingSaleId = null
                }
            }
        }
    }

    fun resetRetryState() {
        retryState = FormState.Idle
    }

    fun issueCreditNote(saleId: String, motif: String?, items: List<CreditNoteItemRequest>?) {
        creditNoteState = FormState.Loading
        viewModelScope.launch {
            when (val result = saleRepository.issueCreditNote(storeId, saleId, motif, items)) {
                is ApiResult.Success -> {
                    creditNoteState = FormState.Idle
                    replaceSale(result.data)
                }
                is ApiResult.Error -> creditNoteState = FormState.Error(result.message)
            }
        }
    }

    fun resetCreditNoteState() {
        creditNoteState = FormState.Idle
    }

    fun applyDiscount(saleId: String, percentage: Double, motif: String?) {
        discountState = FormState.Loading
        viewModelScope.launch {
            when (val result = saleRepository.applyDiscount(storeId, saleId, percentage, motif)) {
                is ApiResult.Success -> {
                    discountState = FormState.Idle
                    replaceSale(result.data)
                }
                is ApiResult.Error -> discountState = FormState.Error(result.message)
            }
        }
    }

    fun resetDiscountState() {
        discountState = FormState.Idle
    }
}

class SaleViewModelFactory(
    private val saleRepository: SaleRepository,
    private val inventoryRepository: InventoryRepository,
    private val clientRepository: ClientRepository,
    private val storeRepository: StoreRepository,
    private val storeId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return SaleViewModel(saleRepository, inventoryRepository, clientRepository, storeRepository, storeId) as T
    }
}
