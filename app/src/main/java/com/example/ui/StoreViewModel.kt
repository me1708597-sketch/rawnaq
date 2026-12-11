package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CatalogDataSource
import com.example.data.StoreRepository
import com.example.model.CartItem
import com.example.model.CatalogCategory
import com.example.model.CatalogProduct
import com.example.model.FavoriteItem
import com.example.model.OrderRecord
import com.example.model.PaymentMethod
import com.example.model.StoreCategory
import com.example.model.StoreProduct
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ProductSortOption(val label: String) {
    FEATURED("الأكثر تميزاً"),
    PRICE_LOW_HIGH("الأقل سعراً"),
    PRICE_HIGH_LOW("الأعلى سعراً"),
    TOP_RATED("الأعلى تقييماً")
}

data class CartPricingSummary(
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val shippingFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val totalItemCount: Int = 0,
    val appliedPromoCode: String? = null
)

class StoreViewModel(
    private val repository: StoreRepository,
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String?
) : ViewModel() {

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(ProductSortOption.FEATURED)
    val sortOption: StateFlow<ProductSortOption> = _sortOption.asStateFlow()

    private val _appliedPromoCode = MutableStateFlow<String?>(null)
    val appliedPromoCode: StateFlow<String?> = _appliedPromoCode.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val cloudCategoriesState: StateFlow<List<StoreCategory>> = repository.observeCategories(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error, "تعذر مزامنة أقسام المتجر")
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val allCategories: StateFlow<List<CatalogCategory>> = cloudCategoriesState
        .map { cloudCats -> CatalogDataSource.mergeWithCloudCategories(cloudCats) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CatalogDataSource.defaultCategories
        )

    val activeCategories: StateFlow<List<CatalogCategory>> = allCategories
        .map { list -> list.filter { it.active } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CatalogDataSource.defaultCategories
        )

    private val cloudProductsState: StateFlow<List<StoreProduct>> = repository.observeProducts(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error, "تعذر مزامنة كتالوج المنتجات")
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val allCatalogProducts: StateFlow<List<CatalogProduct>> = combine(
        cloudProductsState,
        allCategories
    ) { cloudList, categories ->
        CatalogDataSource.mergeWithCloudProducts(cloudList, categories)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CatalogDataSource.products
    )

    val activeCatalogProducts: StateFlow<List<CatalogProduct>> = combine(
        allCatalogProducts,
        allCategories
    ) { list, categories ->
        val inactiveCategoryIds = categories.filter { !it.active }.map { it.id }.toSet()
        list.filter { it.active && !inactiveCategoryIds.contains(it.categoryId) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CatalogDataSource.products
    )

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "تعذر تحميل بيانات الحساب")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val cartState: StateFlow<UiState<List<CartItem>>> = repository.observeCart(currentUserId)
        .map<List<CartItem>, UiState<List<CartItem>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "تعذر تحميل حقيبة التسوق")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val favoritesState: StateFlow<UiState<List<FavoriteItem>>> = repository.observeFavorites(currentUserId)
        .map<List<FavoriteItem>, UiState<List<FavoriteItem>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "تعذر تحميل المفضلة")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val ordersState: StateFlow<UiState<List<OrderRecord>>> = repository.observeOrders(currentUserId)
        .map<List<OrderRecord>, UiState<List<OrderRecord>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "تعذر تحميل سجل الطلبات")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val filteredProducts: StateFlow<List<CatalogProduct>> = combine(
        activeCatalogProducts,
        _selectedCategoryId,
        _searchQuery,
        _sortOption
    ) { catalog, categoryId, query, sort ->
        val normalizedQuery = query.trim()
        val base = catalog.filter { product ->
            val matchesCat = categoryId == null || product.categoryId == categoryId
            val matchesQuery = normalizedQuery.isBlank() ||
                product.title.contains(normalizedQuery, ignoreCase = true) ||
                product.brand.contains(normalizedQuery, ignoreCase = true) ||
                product.description.contains(normalizedQuery, ignoreCase = true) ||
                product.categoryTitle.contains(normalizedQuery, ignoreCase = true)
            matchesCat && matchesQuery
        }
        when (sort) {
            ProductSortOption.FEATURED -> base.sortedByDescending { if (it.featured) 1 else 0 }
            ProductSortOption.PRICE_LOW_HIGH -> base.sortedBy { it.price }
            ProductSortOption.PRICE_HIGH_LOW -> base.sortedByDescending { it.price }
            ProductSortOption.TOP_RATED -> base.sortedByDescending { it.rating }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CatalogDataSource.products
    )

    val favoriteProductIds: StateFlow<Set<String>> = favoritesState
        .map { state ->
            when (state) {
                is UiState.Success -> state.data.map { it.productId }.toSet()
                else -> emptySet()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    val cartPricing: StateFlow<CartPricingSummary> = combine(
        cartState,
        _appliedPromoCode
    ) { cartUi, promo ->
        val items = (cartUi as? UiState.Success)?.data ?: emptyList()
        if (items.isEmpty()) {
            CartPricingSummary(appliedPromoCode = promo)
        } else {
            val subtotal = items.sumOf { it.unitPrice * it.quantity }
            val discountRate = promo?.let { CatalogDataSource.promoDiscounts[it] } ?: 0.0
            val discount = (subtotal * discountRate)
            val afterDiscount = (subtotal - discount).coerceAtLeast(0.0)
            val shipping = if (afterDiscount >= CatalogDataSource.FREE_SHIPPING_THRESHOLD) {
                0.0
            } else {
                CatalogDataSource.STANDARD_SHIPPING_FEE
            }
            CartPricingSummary(
                subtotal = subtotal,
                discount = discount,
                shippingFee = shipping,
                totalAmount = afterDiscount + shipping,
                totalItemCount = items.sumOf { it.quantity.toInt() },
                appliedPromoCode = promo
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CartPricingSummary()
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, initialDisplayName, initialEmail)
            _isAdmin.value = repository.checkIsAdmin(currentUserId)
        }
    }

    fun selectCategory(categoryId: String?) {
        _selectedCategoryId.value = categoryId
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectSortOption(option: ProductSortOption) {
        _sortOption.value = option
    }

    fun applyPromoCode(rawCode: String) {
        val normalized = rawCode.trim().uppercase()
        if (normalized.isEmpty()) {
            _appliedPromoCode.value = null
            _events.tryEmit("تمت إزالة كود الخصم")
            return
        }
        val rate = CatalogDataSource.promoDiscounts[normalized]
        if (rate != null) {
            _appliedPromoCode.value = normalized
            val pct = (rate * 100).toInt()
            _events.tryEmit("تم تفعيل كود $normalized بخصم $pct%")
        } else {
            _events.tryEmit("كود الخصم غير صالح. جربي MISR15 أو CAIRO10")
        }
    }

    fun addToCart(product: CatalogProduct, variantIndex: Int = 0, quantity: Int = 1) {
        viewModelScope.launch {
            val result = repository.addToCart(currentUserId, product, variantIndex, quantity)
            if (result.isSuccess) {
                _events.tryEmit("تمت إضافة «${product.title}» إلى الحقيبة")
            } else {
                _events.tryEmit("تعذر إضافة المنتج، يرجى المحاولة مجدداً")
            }
        }
    }

    fun updateCartQuantity(cartItemId: String, newQuantity: Int) {
        viewModelScope.launch {
            val result = repository.updateCartItemQuantity(currentUserId, cartItemId, newQuantity)
            if (result.isFailure) {
                _events.tryEmit("تعذر تحديث الكمية")
            }
        }
    }

    fun removeFromCart(cartItemId: String) {
        viewModelScope.launch {
            val result = repository.removeCartItem(currentUserId, cartItemId)
            if (result.isSuccess) {
                _events.tryEmit("تمت إزالة المنتج من الحقيبة")
            } else {
                _events.tryEmit("تعذر حذف المنتج من الحقيبة")
            }
        }
    }

    fun toggleFavorite(product: CatalogProduct) {
        val currentlyFav = favoriteProductIds.value.contains(product.id)
        viewModelScope.launch {
            val result = repository.toggleFavorite(currentUserId, product, currentlyFav)
            if (result.isSuccess) {
                val msg = if (currentlyFav) {
                    "تمت إزالة «${product.title}» من المفضلة"
                } else {
                    "تم حفظ «${product.title}» في المفضلة"
                }
                _events.tryEmit(msg)
            } else {
                _events.tryEmit("تعذر تحديث المفضلة")
            }
        }
    }

    fun saveCategoryFromAdmin(
        existingId: String?,
        title: String,
        subtitle: String,
        accentHex: Long,
        imageBase64: String?,
        active: Boolean,
        onSaved: (String) -> Unit
    ) {
        val sortOrder = existingId?.let { id ->
            allCategories.value.firstOrNull { it.id == id }?.sortOrder
        } ?: ((allCategories.value.maxOfOrNull { it.sortOrder } ?: 4) + 1)

        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.saveCategory(
                userId = currentUserId,
                existingId = existingId,
                title = title,
                subtitle = subtitle,
                accentHex = accentHex,
                imageBase64 = imageBase64,
                sortOrder = sortOrder,
                active = active
            )
            _isSubmitting.value = false
            result.onSuccess { catId ->
                _events.tryEmit(if (existingId == null) "تمت إضافة القسم الجديد بنجاح" else "تم تحديث القسم")
                onSaved(catId)
            }.onFailure { error ->
                _events.tryEmit(error.localizedMessage ?: "تعذر حفظ القسم، تأكدي من صلاحيات الإدارة")
            }
        }
    }

    fun toggleCategoryVisibility(category: CatalogCategory, active: Boolean) {
        viewModelScope.launch {
            val result = repository.saveCategory(
                userId = currentUserId,
                existingId = category.id,
                title = category.title,
                subtitle = category.subtitle,
                accentHex = category.accentHex,
                imageBase64 = category.imageBase64,
                sortOrder = category.sortOrder,
                active = active
            )
            if (result.isSuccess) {
                _events.tryEmit(if (active) "تم إظهار قسم «${category.title}»" else "تم إخفاء قسم «${category.title}»")
            } else {
                _events.tryEmit("تعذر تحديث حالة القسم")
            }
        }
    }

    fun deleteCloudCategory(category: CatalogCategory) {
        viewModelScope.launch {
            val result = repository.deleteCategory(currentUserId, category.id)
            if (result.isSuccess) {
                if (_selectedCategoryId.value == category.id) {
                    _selectedCategoryId.value = null
                }
                _events.tryEmit("تم حذف قسم «${category.title}»")
            } else {
                _events.tryEmit("تعذر حذف القسم")
            }
        }
    }

    fun saveProductFromAdmin(
        existingId: String?,
        title: String,
        brand: String,
        categoryId: String,
        price: Double,
        originalPrice: Double?,
        badge: String?,
        description: String,
        highlights: List<String>,
        variants: List<String>,
        imageBase64: String?,
        usageTip: String,
        featured: Boolean,
        active: Boolean,
        onSaved: () -> Unit
    ) {
        val fallback = existingId?.let { id -> CatalogDataSource.findById(id, allCatalogProducts.value) }
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.saveProduct(
                userId = currentUserId,
                existingId = existingId,
                title = title,
                brand = brand,
                categoryId = categoryId,
                price = price,
                originalPrice = originalPrice,
                badge = badge,
                description = description,
                highlights = highlights,
                variants = variants,
                imageBase64 = imageBase64,
                usageTip = usageTip,
                featured = featured,
                active = active,
                fallbackDefaults = fallback
            )
            _isSubmitting.value = false
            result.onSuccess {
                _events.tryEmit(if (existingId == null) "تمت إضافة الصنف الجديد بنجاح" else "تم حفظ تعديلات الصنف")
                onSaved()
            }.onFailure { error ->
                _events.tryEmit(error.localizedMessage ?: "تعذر حفظ الصنف، تأكدي من صلاحيات الإدارة")
            }
        }
    }

    fun quickUpdateProductPrice(
        product: CatalogProduct,
        newPrice: Double,
        newOriginalPrice: Double?
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.saveProduct(
                userId = currentUserId,
                existingId = product.id,
                title = product.title,
                brand = product.brand,
                categoryId = product.categoryId,
                price = newPrice,
                originalPrice = newOriginalPrice,
                badge = product.badge,
                description = product.description,
                highlights = product.highlights,
                variants = product.variants,
                imageBase64 = product.imageBase64,
                usageTip = product.usageTip,
                featured = product.featured,
                active = product.active,
                fallbackDefaults = product
            )
            _isSubmitting.value = false
            if (result.isSuccess) {
                _events.tryEmit("تم تحديث سعر «${product.title}» إلى ${CatalogDataSource.formatSar(newPrice)}")
            } else {
                _events.tryEmit("تعذر تحديث السعر")
            }
        }
    }

    fun toggleProductVisibility(product: CatalogProduct, active: Boolean) {
        viewModelScope.launch {
            val result = repository.saveProduct(
                userId = currentUserId,
                existingId = product.id,
                title = product.title,
                brand = product.brand,
                categoryId = product.categoryId,
                price = product.price,
                originalPrice = product.originalPrice,
                badge = product.badge,
                description = product.description,
                highlights = product.highlights,
                variants = product.variants,
                imageBase64 = product.imageBase64,
                usageTip = product.usageTip,
                featured = product.featured,
                active = active,
                fallbackDefaults = product
            )
            if (result.isSuccess) {
                _events.tryEmit(if (active) "تم إظهار «${product.title}» في المتجر" else "تم إخفاء «${product.title}» مؤقتاً")
            } else {
                _events.tryEmit("تعذر تحديث حالة الصنف")
            }
        }
    }

    fun deleteCloudProduct(product: CatalogProduct) {
        viewModelScope.launch {
            val result = repository.deleteProduct(currentUserId, product.id)
            if (result.isSuccess) {
                _events.tryEmit("تم حذف «${product.title}» من السحابة")
            } else {
                _events.tryEmit("تعذر حذف الصنف")
            }
        }
    }

    fun saveAddressProfile(
        displayName: String,
        phone: String,
        city: String,
        addressLine: String
    ) {
        if (displayName.trim().length < 2) {
            _events.tryEmit("يرجى إدخال الاسم الكامل")
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.updateProfileAddress(
                userId = currentUserId,
                displayName = displayName,
                phone = phone,
                city = city,
                addressLine = addressLine
            )
            _isSubmitting.value = false
            if (result.isSuccess) {
                _events.tryEmit("تم حفظ بيانات العنوان بنجاح")
            } else {
                _events.tryEmit("تعذر حفظ بيانات الحساب")
            }
        }
    }

    fun submitOrder(
        recipientName: String,
        phone: String,
        city: String,
        addressLine: String,
        paymentMethod: PaymentMethod,
        notes: String?,
        onOrderConfirmed: (String) -> Unit
    ) {
        val items = (cartState.value as? UiState.Success)?.data ?: emptyList()
        if (items.isEmpty()) {
            _events.tryEmit("حقيبة التسوق فارغة")
            return
        }
        if (recipientName.trim().length < 2) {
            _events.tryEmit("يرجى إدخال اسم المستلم")
            return
        }
        if (phone.trim().length < 6) {
            _events.tryEmit("يرجى إدخال رقم موبايل مصري صحيح")
            return
        }
        if (addressLine.trim().length < 4) {
            _events.tryEmit("يرجى كتابة العنوان التفصيلي (الحي والشارع)")
            return
        }
        val pricing = cartPricing.value
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.placeOrder(
                userId = currentUserId,
                cartItems = items,
                recipientName = recipientName,
                phone = phone,
                city = city,
                addressLine = addressLine,
                paymentMethod = paymentMethod,
                promoCode = pricing.appliedPromoCode,
                subtotal = pricing.subtotal,
                discount = pricing.discount,
                shippingFee = pricing.shippingFee,
                totalAmount = pricing.totalAmount,
                notes = notes
            )
            _isSubmitting.value = false
            result.onSuccess { orderNumber ->
                _appliedPromoCode.value = null
                _events.tryEmit("تم تأكيد طلبك رقم $orderNumber بنجاح!")
                onOrderConfirmed(orderNumber)
            }.onFailure { error ->
                _events.tryEmit(error.localizedMessage ?: "تعذر إتمام الطلب، يرجى المحاولة مجدداً")
            }
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            val result = repository.cancelOrder(currentUserId, orderId)
            if (result.isSuccess) {
                _events.tryEmit("تم إلغاء الطلب")
            } else {
                _events.tryEmit("تعذر إلغاء هذا الطلب")
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable, fallbackMessage: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Stream error", rootError)
        return UiState.Error(rootError.localizedMessage ?: fallbackMessage)
    }

    private companion object {
        const val TAG = "StoreViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
