package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.LocalCatalog
import com.example.data.model.AppDestination
import com.example.data.model.Coupon
import com.example.data.model.DeliveryArea
import com.example.data.model.DeliverySlot
import com.example.data.model.GroceryCategory
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.Product
import com.example.data.model.SortOption
import com.example.data.remote.FirestoreCartItem
import com.example.data.remote.FirestoreNotification
import com.example.data.remote.FirestoreOrder
import com.example.data.repository.FirestoreBazarRepository
import com.example.util.AdminPinManager
import com.example.util.BazarNotificationHelper
import com.example.util.bengaliMessageForFirestoreError
import com.example.util.formatTaka
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class CartLineItem(
    val entity: FirestoreCartItem,
    val product: Product
) {
    val lineTotal: Int get() = product.price * entity.quantityInt
}

@Immutable
data class BazarUiState(
    val currentDestination: AppDestination = AppDestination.HOME,
    val products: List<Product> = LocalCatalog.products,
    val selectedArea: DeliveryArea = LocalCatalog.deliveryAreas.first(),
    val selectedCategory: GroceryCategory? = null,
    val sortOption: SortOption = SortOption.POPULAR,
    val searchQuery: String = "",
    val cartItems: List<CartLineItem> = emptyList(),
    val orders: List<FirestoreOrder> = emptyList(),
    val notifications: List<FirestoreNotification> = emptyList(),
    val selectedProduct: Product? = null,
    val showLocationSheet: Boolean = false,
    val deliverySlot: DeliverySlot = DeliverySlot.EXPRESS,
    val paymentMethod: PaymentMethod = PaymentMethod.COD,
    val appliedCoupon: Coupon? = null,
    val couponErrorBn: String? = null,
    val customerName: String = "",
    val customerPhone: String = "",
    val addressNote: String = "",
    val placedOrderDialog: FirestoreOrder? = null,
    val isPlacingOrder: Boolean = false,
    val isAdminUnlocked: Boolean = false,
    val isUsingDefaultAdminPin: Boolean = true,
    val adminPinErrorBn: String? = null,
    val isCloudAdmin: Boolean = false,
    val userEmail: String = "",
    val userDisplayName: String = "",
    val syncErrorBn: String? = null
) {
    val totalCartQuantity: Int get() = cartItems.sumOf { it.entity.quantityInt }
    val unreadNotificationCount: Int get() = notifications.count { !it.read }
    val subtotal: Int get() = cartItems.sumOf { it.lineTotal }
    val freeDeliveryThreshold: Int get() = 499
    val deliveryFee: Int
        get() = if (cartItems.isEmpty() || subtotal >= freeDeliveryThreshold) 0 else 25
    val amountNeededForFreeDelivery: Int
        get() = (freeDeliveryThreshold - subtotal).coerceAtLeast(0)
    val discountAmount: Int
        get() {
            val coupon = appliedCoupon ?: return 0
            if (subtotal < coupon.minOrder) return 0
            return if (coupon.isPercentage) {
                ((subtotal * coupon.discountAmount) / 100).coerceAtMost(100)
            } else {
                coupon.discountAmount
            }
        }
    val grandTotal: Int get() = (subtotal + deliveryFee - discountAmount).coerceAtLeast(0)

    val cartQuantityMap: Map<String, Int>
        get() = cartItems.associate { it.product.id to it.entity.quantityInt }

    val totalSales: Int get() = orders.sumOf { it.totalAmountInt }
    val totalOrderCount: Int get() = orders.size
    val inStockCount: Int get() = products.count { it.inStock }
    val outOfStockCount: Int get() = products.count { !it.inStock }

    fun countOrdersByStatus(status: OrderStatus): Int =
        orders.count { OrderStatus.fromKey(it.statusKey) == status }

    val filteredProducts: List<Product>
        get() {
            val query = searchQuery.trim().lowercase()
            val base = products.filter { product ->
                val matchesCategory = selectedCategory == null || product.category == selectedCategory
                val matchesQuery = query.isEmpty() ||
                    product.nameBn.lowercase().contains(query) ||
                    product.category.titleBn.lowercase().contains(query) ||
                    product.category.shortBn.lowercase().contains(query) ||
                    product.descriptionBn.lowercase().contains(query) ||
                    product.sourceBn.lowercase().contains(query)
                matchesCategory && matchesQuery
            }
            return when (sortOption) {
                SortOption.POPULAR -> base.sortedWith(
                    compareByDescending<Product> { it.inStock }
                        .thenByDescending { it.isPopular }
                        .thenByDescending { it.rating }
                )
                SortOption.PRICE_LOW -> base.sortedWith(
                    compareByDescending<Product> { it.inStock }.thenBy { it.price }
                )
                SortOption.PRICE_HIGH -> base.sortedWith(
                    compareByDescending<Product> { it.inStock }.thenByDescending { it.price }
                )
                SortOption.DISCOUNT -> base.sortedWith(
                    compareByDescending<Product> { it.inStock }.thenByDescending { it.discountPercent }
                )
            }
        }

    val dealProducts: List<Product>
        get() = products.filter { it.isTodayDeal && it.inStock }
            .ifEmpty { products.filter { it.inStock && it.discountPercent >= 10 }.take(6) }

    val popularProducts: List<Product>
        get() = products.filter { it.isPopular }
            .sortedByDescending { it.inStock }
}

private data class LocalFormState(
    val destination: AppDestination = AppDestination.HOME,
    val selectedArea: DeliveryArea = LocalCatalog.deliveryAreas.first(),
    val selectedCategory: GroceryCategory? = null,
    val sortOption: SortOption = SortOption.POPULAR,
    val searchQuery: String = "",
    val selectedProductId: String? = null,
    val showLocationSheet: Boolean = false,
    val deliverySlot: DeliverySlot = DeliverySlot.EXPRESS,
    val paymentMethod: PaymentMethod = PaymentMethod.COD,
    val appliedCoupon: Coupon? = null,
    val couponErrorBn: String? = null,
    val customerName: String = "",
    val customerPhone: String = "",
    val addressNote: String = "",
    val placedOrderDialog: FirestoreOrder? = null,
    val isPlacingOrder: Boolean = false,
    val isAdminUnlocked: Boolean = false,
    val isUsingDefaultAdminPin: Boolean = true,
    val adminPinErrorBn: String? = null,
    val isCloudAdmin: Boolean = false,
    val syncErrorBn: String? = null
)

class BazarViewModel(
    private val application: Application,
    private val repository: FirestoreBazarRepository
) : ViewModel() {

    private val pinManager = AdminPinManager(application)
    private val currentUser = Firebase.auth.currentUser
    private val formState = MutableStateFlow(
        LocalFormState(
            customerName = currentUser?.displayName.orEmpty(),
            isUsingDefaultAdminPin = pinManager.isUsingDefaultPin(),
            isCloudAdmin = repository.isVerifiedAdminEmail
        )
    )
    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    init {
        BazarNotificationHelper.ensureChannel(application)
        viewModelScope.launch {
            val isAdmin = repository.checkIsAdminRecord().getOrDefault(repository.isVerifiedAdminEmail)
            formState.update { it.copy(isCloudAdmin = isAdmin) }
            repository.ensureInitialData(isAdminUser = isAdmin)
        }
    }

    private fun <T> Flow<List<T>>.safeListFlow(defaultValue: List<T>): Flow<List<T>> =
        this.map { it }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                formState.update { it.copy(syncErrorBn = bengaliMessageForFirestoreError(rootError)) }
                emit(defaultValue)
            }

    private val productsStream = repository.observeProducts()
        .map { remoteList ->
            if (remoteList.isEmpty()) LocalCatalog.products else remoteList
        }
        .safeListFlow(LocalCatalog.products)

    private val cartStream = repository.observeCartItems()
        .safeListFlow(emptyList())

    private val ordersStream = repository.observeOrders(isAdminView = repository.isVerifiedAdminEmail)
        .safeListFlow(emptyList())

    private val notificationsStream = repository.observeNotifications()
        .safeListFlow(emptyList())

    val uiState: StateFlow<BazarUiState> = combine(
        formState,
        productsStream,
        cartStream,
        ordersStream,
        notificationsStream
    ) { form, products, cartEntities, orders, notifications ->
        val productsById = products.associateBy { it.id }
        val mappedCart = cartEntities.mapNotNull { entity ->
            val product = productsById[entity.productId] ?: return@mapNotNull null
            CartLineItem(entity = entity, product = product)
        }
        val activeSubtotal = mappedCart.sumOf { it.lineTotal }
        val validCoupon = form.appliedCoupon?.takeIf { activeSubtotal >= it.minOrder }
        val selectedProduct = form.selectedProductId?.let { productsById[it] }

        BazarUiState(
            currentDestination = form.destination,
            products = products,
            selectedArea = form.selectedArea,
            selectedCategory = form.selectedCategory,
            sortOption = form.sortOption,
            searchQuery = form.searchQuery,
            cartItems = mappedCart,
            orders = orders,
            notifications = notifications,
            selectedProduct = selectedProduct,
            showLocationSheet = form.showLocationSheet,
            deliverySlot = form.deliverySlot,
            paymentMethod = form.paymentMethod,
            appliedCoupon = validCoupon,
            couponErrorBn = form.couponErrorBn,
            customerName = form.customerName,
            customerPhone = form.customerPhone,
            addressNote = form.addressNote,
            placedOrderDialog = form.placedOrderDialog,
            isPlacingOrder = form.isPlacingOrder,
            isAdminUnlocked = form.isAdminUnlocked,
            isUsingDefaultAdminPin = form.isUsingDefaultAdminPin,
            adminPinErrorBn = form.adminPinErrorBn,
            isCloudAdmin = form.isCloudAdmin,
            userEmail = currentUser?.email.orEmpty(),
            userDisplayName = currentUser?.displayName.orEmpty(),
            syncErrorBn = form.syncErrorBn
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BazarUiState(
            isCloudAdmin = repository.isVerifiedAdminEmail,
            userEmail = currentUser?.email.orEmpty(),
            userDisplayName = currentUser?.displayName.orEmpty()
        )
    )

    fun navigateTo(destination: AppDestination) {
        formState.update { it.copy(destination = destination) }
    }

    fun openCategory(category: GroceryCategory?) {
        formState.update {
            it.copy(
                selectedCategory = category,
                destination = AppDestination.CATEGORIES
            )
        }
    }

    fun selectCategoryFilter(category: GroceryCategory?) {
        formState.update { it.copy(selectedCategory = category) }
    }

    fun selectSortOption(sort: SortOption) {
        formState.update { it.copy(sortOption = sort) }
    }

    fun updateSearchQuery(query: String) {
        formState.update { it.copy(searchQuery = query) }
    }

    fun openProductDetail(product: Product) {
        formState.update { it.copy(selectedProductId = product.id) }
    }

    fun closeProductDetail() {
        formState.update { it.copy(selectedProductId = null) }
    }

    fun openLocationSheet() {
        formState.update { it.copy(showLocationSheet = true) }
    }

    fun closeLocationSheet() {
        formState.update { it.copy(showLocationSheet = false) }
    }

    fun selectDeliveryArea(area: DeliveryArea) {
        formState.update { it.copy(selectedArea = area, showLocationSheet = false) }
        _snackbarEvents.tryEmit("ডেলিভারি এলাকা পরিবর্তন হয়েছে: ${area.nameBn}")
    }

    // === Admin Product CRUD ===
    fun saveProduct(product: Product, isNew: Boolean) {
        viewModelScope.launch {
            repository.upsertProduct(product, isNew)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (isNew) "নতুন পণ্য যুক্ত হয়েছে: ${product.nameBn}"
                        else "পণ্য আপডেট হয়েছে: ${product.nameBn}"
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(bengaliMessageForFirestoreError(err))
                }
        }
    }

    fun toggleProductStock(product: Product, inStock: Boolean) {
        viewModelScope.launch {
            repository.setProductStock(product.id, inStock)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (inStock) "${product.nameBn} এখন স্টকে আছে"
                        else "${product.nameBn} স্টক শেষ হিসেবে চিহ্নিত"
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(bengaliMessageForFirestoreError(err))
                }
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product.id)
                .onSuccess {
                    _snackbarEvents.tryEmit("${product.nameBn} তালিকা থেকে মুছে ফেলা হয়েছে")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(bengaliMessageForFirestoreError(err))
                }
        }
    }

    fun updateOrderStatus(order: FirestoreOrder, status: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(order, status)
                .onSuccess {
                    _snackbarEvents.tryEmit("${order.orderCodeBn} স্ট্যাটাস আপডেট: ${status.labelBn}")
                    BazarNotificationHelper.showBengaliNotification(
                        context = application,
                        titleBn = "অর্ডার আপডেট • ${order.orderCodeBn}",
                        bodyBn = "আপনার অর্ডারটি এখন: ${status.labelBn}।"
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(bengaliMessageForFirestoreError(err))
                }
        }
    }

    // === Admin PIN Security ===
    fun submitAdminPin(pin: String) {
        if (pinManager.verifyPin(pin)) {
            formState.update {
                it.copy(
                    isAdminUnlocked = true,
                    adminPinErrorBn = null
                )
            }
        } else {
            formState.update {
                it.copy(adminPinErrorBn = "ভুল পিন কোড! অনুগ্রহ করে আবার চেষ্টা করুন।")
            }
        }
    }

    fun clearAdminPinError() {
        formState.update { it.copy(adminPinErrorBn = null) }
    }

    fun lockAdminPanel() {
        formState.update {
            it.copy(
                isAdminUnlocked = false,
                adminPinErrorBn = null
            )
        }
        _snackbarEvents.tryEmit("অ্যাডমিন প্যানেল লক করা হয়েছে")
    }

    fun changeAdminPin(currentPin: String, newPin: String, confirmPin: String): String? {
        return when {
            !pinManager.verifyPin(currentPin) -> "বর্তমান পিন কোডটি সঠিক নয়।"
            newPin.length != 4 || !newPin.all { it.isDigit() } -> "নতুন পিন অবশ্যই ৪টি সংখ্যার হতে হবে।"
            newPin != confirmPin -> "নতুন পিন ও নিশ্চিত পিন মিলছে না।"
            else -> {
                pinManager.updatePin(newPin)
                formState.update { it.copy(isUsingDefaultAdminPin = false) }
                _snackbarEvents.tryEmit("অ্যাডমিন পিন সফলভাবে পরিবর্তন হয়েছে")
                null
            }
        }
    }

    // === Cart Actions ===
    fun addToCart(product: Product, optionBn: String = product.cutOptionsBn.firstOrNull().orEmpty()) {
        if (!product.inStock) {
            _snackbarEvents.tryEmit("${product.nameBn} বর্তমানে স্টকে নেই")
            return
        }
        viewModelScope.launch {
            repository.addToCart(product, optionBn)
                .onSuccess {
                    _snackbarEvents.tryEmit("${product.nameBn} কার্টে যোগ করা হয়েছে")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(bengaliMessageForFirestoreError(err))
                }
        }
    }

    fun updateQuantity(productId: String, newQty: Int) {
        viewModelScope.launch {
            repository.updateQuantity(productId, newQty)
                .onFailure { err ->
                    _snackbarEvents.tryEmit(bengaliMessageForFirestoreError(err))
                }
        }
    }

    fun removeFromCart(productId: String) {
        val product = uiState.value.products.find { it.id == productId }
        viewModelScope.launch {
            repository.removeFromCart(productId)
                .onSuccess {
                    if (product != null) {
                        _snackbarEvents.tryEmit("${product.nameBn} কার্ট থেকে সরানো হয়েছে")
                    }
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(bengaliMessageForFirestoreError(err))
                }
        }
    }

    fun clearCart() {
        viewModelScope.launch {
            repository.clearCart()
                .onSuccess {
                    formState.update { it.copy(appliedCoupon = null, couponErrorBn = null) }
                    _snackbarEvents.tryEmit("কার্ট খালি করা হয়েছে")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(bengaliMessageForFirestoreError(err))
                }
        }
    }

    fun selectDeliverySlot(slot: DeliverySlot) {
        formState.update { it.copy(deliverySlot = slot) }
    }

    fun selectPaymentMethod(method: PaymentMethod) {
        formState.update { it.copy(paymentMethod = method) }
    }

    fun updateCustomerName(name: String) {
        formState.update { it.copy(customerName = name) }
    }

    fun updateCustomerPhone(phone: String) {
        formState.update { it.copy(customerPhone = phone) }
    }

    fun updateAddressNote(note: String) {
        formState.update { it.copy(addressNote = note) }
    }

    fun applyCouponCode(rawCode: String) {
        val code = rawCode.trim().uppercase()
        val coupon = LocalCatalog.coupons.find { it.code == code }
        val currentSubtotal = uiState.value.subtotal
        when {
            code.isEmpty() -> formState.update {
                it.copy(couponErrorBn = "অনুগ্রহ করে একটি কুপন কোড লিখুন।")
            }
            coupon == null -> formState.update {
                it.copy(couponErrorBn = "এই কুপন কোডটি সঠিক নয়।")
            }
            currentSubtotal < coupon.minOrder -> formState.update {
                it.copy(
                    couponErrorBn = "এই কুপনের জন্য ন্যূনতম ${formatTaka(coupon.minOrder)}-র বাজার করতে হবে।"
                )
            }
            else -> {
                formState.update { it.copy(appliedCoupon = coupon, couponErrorBn = null) }
                _snackbarEvents.tryEmit("${coupon.code} কুপন সফলভাবে প্রয়োগ হয়েছে!")
            }
        }
    }

    fun removeCoupon() {
        formState.update { it.copy(appliedCoupon = null, couponErrorBn = null) }
    }

    fun placeOrder() {
        val state = uiState.value
        if (state.cartItems.isEmpty() || state.isPlacingOrder) return
        formState.update { it.copy(isPlacingOrder = true) }
        viewModelScope.launch {
            val productsById = state.products.associateBy { it.id }
            repository.placeOrder(
                cartItems = state.cartItems.map { it.entity },
                productsById = productsById,
                customerNameBn = state.customerName.trim(),
                customerPhone = state.customerPhone.trim(),
                subtotal = state.subtotal,
                deliveryFee = state.deliveryFee,
                discount = state.discountAmount,
                totalAmount = state.grandTotal,
                areaNameBn = state.selectedArea.nameBn,
                addressNote = state.addressNote.trim().ifBlank { state.selectedArea.hubBn },
                deliverySlotBn = "${state.deliverySlot.titleBn} (${state.deliverySlot.detailBn})",
                paymentMethodBn = state.paymentMethod.titleBn
            ).onSuccess { order ->
                formState.update {
                    it.copy(
                        isPlacingOrder = false,
                        appliedCoupon = null,
                        couponErrorBn = null,
                        placedOrderDialog = order
                    )
                }
                BazarNotificationHelper.showBengaliNotification(
                    context = application,
                    titleBn = "অর্ডার নিশ্চিত হয়েছে • ${order.orderCodeBn}",
                    bodyBn = "${order.areaNameBn} এলাকায় আপনার ${formatTaka(order.totalAmountInt)}-র তাজা বাজারের অর্ডার গ্রহণ করা হয়েছে।"
                )
            }.onFailure { err ->
                formState.update { it.copy(isPlacingOrder = false) }
                _snackbarEvents.tryEmit(bengaliMessageForFirestoreError(err))
            }
        }
    }

    fun dismissOrderDialog(navigateToOrders: Boolean) {
        formState.update {
            it.copy(
                placedOrderDialog = null,
                destination = if (navigateToOrders) AppDestination.NOTIFICATIONS else AppDestination.HOME
            )
        }
    }

    fun reorder(order: FirestoreOrder) {
        viewModelScope.launch {
            val productsById = uiState.value.products.associateBy { it.id }
            repository.reorder(order.itemIdsSerialized, productsById)
                .onSuccess { added ->
                    if (added > 0) {
                        _snackbarEvents.tryEmit("${order.orderCodeBn} অর্ডারের পণ্যগুলো কার্টে যোগ হয়েছে")
                        formState.update { it.copy(destination = AppDestination.CART) }
                    } else {
                        _snackbarEvents.tryEmit("এই অর্ডারের পণ্যগুলো বর্তমানে স্টকে নেই")
                    }
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(bengaliMessageForFirestoreError(err))
                }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
                .onFailure { err ->
                    _snackbarEvents.tryEmit(bengaliMessageForFirestoreError(err))
                }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
                .onSuccess {
                    _snackbarEvents.tryEmit("সব বিজ্ঞপ্তি পঠিত হিসেবে চিহ্নিত হয়েছে")
                }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(bengaliMessageForFirestoreError(err))
                }
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            repository.deleteNotification(id)
                .onFailure { err ->
                    _snackbarEvents.tryEmit(bengaliMessageForFirestoreError(err))
                }
        }
    }
}
