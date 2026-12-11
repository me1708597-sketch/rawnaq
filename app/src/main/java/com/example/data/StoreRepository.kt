package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CartItem
import com.example.model.CatalogProduct
import com.example.model.FavoriteItem
import com.example.model.OrderRecord
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.StoreCategory
import com.example.model.StoreProduct
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول عبر Google قبل تنفيذ العملية.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "تغير الحساب النشط؛ تم إيقاف العملية." }
        }
        return uid
    }

    suspend fun checkIsAdmin(userId: String): Boolean {
        val user = auth.currentUser ?: return false
        if (user.uid != userId) return false
        if (user.isEmailVerified && user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        return try {
            db.collection("admins").document(userId).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun observeCategories(userId: String): Flow<List<StoreCategory>> = flow {
        val uid = requireUserId(userId)
        val colRef = db.collection("categories")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StoreCategory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.sortOrder }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun saveCategory(
        userId: String,
        existingId: String?,
        title: String,
        subtitle: String,
        accentHex: Long,
        imageBase64: String?,
        sortOrder: Int,
        active: Boolean
    ): Result<String> {
        val categoryId = existingId?.takeIf { it.isNotBlank() }
            ?: "cat_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        var path = "categories/$categoryId"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            val cleanSubtitle = subtitle.trim().take(120)
            require(cleanTitle.length in 2..60) { "اسم القسم يجب أن يكون بين 2 و 60 حرفاً" }
            require(imageBase64 == null || imageBase64.length <= 350000) {
                "حجم الصورة كبير جداً، يرجى اختيار صورة أصغر"
            }
            val safeSortOrder = sortOrder.coerceIn(0, 9999).toLong()

            val docRef = db.collection("categories").document(categoryId)
            path = docRef.path
            val existingSnap = docRef.get().await()

            if (existingSnap.exists()) {
                val updatePayload = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "subtitle" to cleanSubtitle,
                    "accentHex" to accentHex,
                    "sortOrder" to safeSortOrder,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!imageBase64.isNullOrBlank()) {
                    updatePayload["imageBase64"] = imageBase64
                } else if (existingSnap.contains("imageBase64")) {
                    updatePayload["imageBase64"] = FieldValue.delete()
                }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "title" to cleanTitle,
                    "subtitle" to cleanSubtitle,
                    "accentHex" to accentHex,
                    "imageBase64" to imageBase64?.takeIf { it.isNotBlank() },
                    "sortOrder" to safeSortOrder,
                    "active" to active,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            }
            Result.success(categoryId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(userId: String, categoryId: String): Result<Unit> {
        var path = "categories/$categoryId"
        return try {
            requireUserId(userId)
            require(categoryId.isNotBlank()) { "معرّف القسم غير صالح" }
            val docRef = db.collection("categories").document(categoryId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeProducts(userId: String): Flow<List<StoreProduct>> = flow {
        val uid = requireUserId(userId)
        val colRef = db.collection("products")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StoreProduct::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun saveProduct(
        userId: String,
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
        fallbackDefaults: CatalogProduct?
    ): Result<String> {
        val productId = existingId?.takeIf { it.isNotBlank() }
            ?: "prod_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        var path = "products/$productId"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            val cleanBrand = brand.trim()
            val cleanDesc = description.trim()
            val cleanVariants = variants.map { it.trim() }.filter { it.isNotEmpty() }.take(15)
            val cleanHighlights = highlights.map { it.trim() }.filter { it.isNotEmpty() }.take(10)

            require(cleanTitle.length in 2..120) { "اسم المنتج يجب أن يكون بين 2 و 120 حرفاً" }
            require(cleanBrand.length in 1..80) { "اسم العلامة التجارية مطلوب" }
            require(price > 0.0 && price <= 500000.0) { "يرجى إدخال سعر صحيح أكبر من صفر" }
            require(originalPrice == null || (originalPrice > 0.0 && originalPrice <= 500000.0)) {
                "السعر قبل الخصم غير صالح"
            }
            require(cleanDesc.length in 2..1200) { "وصف المنتج يجب أن يكون حرفين على الأقل" }
            require(cleanVariants.isNotEmpty()) { "يرجى إضافة خيار واحد على الأقل (مقاس أو درجة)" }
            require(imageBase64 == null || imageBase64.length <= 350000) {
                "حجم الصورة كبير جداً، يرجى اختيار صورة أصغر"
            }

            val docRef = db.collection("products").document(productId)
            path = docRef.path
            val existingSnap = docRef.get().await()

            val cleanCatId = categoryId.trim().ifBlank { "FASHION" }
            if (existingSnap.exists()) {
                val updatePayload = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "brand" to cleanBrand,
                    "category" to cleanCatId,
                    "price" to price,
                    "description" to cleanDesc,
                    "highlights" to cleanHighlights,
                    "variants" to cleanVariants,
                    "usageTip" to usageTip.trim().take(500),
                    "featured" to featured,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (originalPrice != null) {
                    updatePayload["originalPrice"] = originalPrice
                } else if (existingSnap.contains("originalPrice")) {
                    updatePayload["originalPrice"] = FieldValue.delete()
                }
                val cleanBadge = badge?.trim()?.takeIf { it.isNotEmpty() }?.take(40)
                if (cleanBadge != null) {
                    updatePayload["badge"] = cleanBadge
                } else if (existingSnap.contains("badge")) {
                    updatePayload["badge"] = FieldValue.delete()
                }
                if (!imageBase64.isNullOrBlank()) {
                    updatePayload["imageBase64"] = imageBase64
                } else if (existingSnap.contains("imageBase64")) {
                    updatePayload["imageBase64"] = FieldValue.delete()
                }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "title" to cleanTitle,
                    "brand" to cleanBrand,
                    "category" to cleanCatId,
                    "price" to price,
                    "originalPrice" to originalPrice,
                    "rating" to (fallbackDefaults?.rating ?: 4.9),
                    "reviewCount" to (fallbackDefaults?.reviewCount?.toLong() ?: 1L),
                    "badge" to badge?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
                    "description" to cleanDesc,
                    "highlights" to cleanHighlights,
                    "variants" to cleanVariants,
                    "imageBase64" to imageBase64?.takeIf { it.isNotBlank() },
                    "usageTip" to usageTip.trim().take(500),
                    "featured" to featured,
                    "active" to active,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            }
            Result.success(productId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(userId: String, productId: String): Result<Unit> {
        var path = "products/$productId"
        return try {
            requireUserId(userId)
            require(productId.isNotBlank()) { "معرّف المنتج غير صالح" }
            val docRef = db.collection("products").document(productId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val uid = requireUserId(userId)
        val colRef = db.collection("users").document(uid).collection("cartItems")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CartItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    fun observeFavorites(userId: String): Flow<List<FavoriteItem>> = flow {
        val uid = requireUserId(userId)
        val colRef = db.collection("users").document(uid).collection("favorites")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FavoriteItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    fun observeOrders(userId: String): Flow<List<OrderRecord>> = flow {
        val uid = requireUserId(userId)
        val colRef = db.collection("users").document(uid).collection("orders")
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        OrderRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String?
    ): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName.trim().ifBlank { "عميلة رونق" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileAddress(
        userId: String,
        displayName: String,
        phone: String,
        city: String,
        addressLine: String
    ): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = displayName.trim().ifBlank { "عميلة رونق" }.take(80)
            val safePhone = phone.trim().take(30)
            val safeCity = city.trim().take(60)
            val safeAddress = addressLine.trim().take(200)
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val updates = mapOf(
                    "displayName" to safeName,
                    "phone" to safePhone,
                    "city" to safeCity,
                    "addressLine" to safeAddress,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "phone" to safePhone,
                    "city" to safeCity,
                    "addressLine" to safeAddress,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addToCart(
        userId: String,
        product: CatalogProduct,
        variantIndex: Int,
        quantityDelta: Int = 1
    ): Result<Unit> {
        val safeVariantIdx = variantIndex.coerceIn(0, (product.variants.size - 1).coerceAtLeast(0))
        val variantLabel = product.variants.getOrNull(safeVariantIdx)?.take(60) ?: "افتراضي"
        val docId = "${product.id}_$safeVariantIdx"
        var path = "users/$userId/cartItems/$docId"
        return try {
            val uid = requireUserId(userId)
            require(quantityDelta in 1..99) { "الكمية غير صالحة" }
            val docRef = db.collection("users").document(uid)
                .collection("cartItems").document(docId)
            path = docRef.path
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val currentQty = existingSnap.getLong("quantity") ?: 1L
                val nextQty = (currentQty + quantityDelta).coerceIn(1L, 99L)
                docRef.update(
                    mapOf(
                        "quantity" to nextQty,
                        "variantLabel" to variantLabel,
                        "unitPrice" to product.price,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "productId" to product.id,
                    "productTitle" to product.title.take(120),
                    "category" to product.categoryId,
                    "variantLabel" to variantLabel,
                    "unitPrice" to product.price,
                    "quantity" to quantityDelta.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCartItemQuantity(
        userId: String,
        cartItemId: String,
        newQuantity: Int
    ): Result<Unit> {
        var path = "users/$userId/cartItems/$cartItemId"
        return try {
            val uid = requireUserId(userId)
            require(cartItemId.isNotBlank()) { "معرّف العنصر غير صالح" }
            val docRef = db.collection("users").document(uid)
                .collection("cartItems").document(cartItemId)
            path = docRef.path
            if (newQuantity <= 0) {
                docRef.delete().await()
            } else {
                val clamped = newQuantity.coerceIn(1, 99).toLong()
                docRef.update(
                    mapOf(
                        "quantity" to clamped,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeCartItem(userId: String, cartItemId: String): Result<Unit> {
        var path = "users/$userId/cartItems/$cartItemId"
        return try {
            val uid = requireUserId(userId)
            require(cartItemId.isNotBlank()) { "معرّف العنصر غير صالح" }
            val docRef = db.collection("users").document(uid)
                .collection("cartItems").document(cartItemId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(
        userId: String,
        product: CatalogProduct,
        currentlyFavorite: Boolean
    ): Result<Unit> {
        var path = "users/$userId/favorites/${product.id}"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("favorites").document(product.id)
            path = docRef.path
            if (currentlyFavorite) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "productId" to product.id,
                    "productTitle" to product.title.take(120),
                    "category" to product.categoryId,
                    "unitPrice" to product.price,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
        userId: String,
        cartItems: List<CartItem>,
        recipientName: String,
        phone: String,
        city: String,
        addressLine: String,
        paymentMethod: PaymentMethod,
        promoCode: String?,
        subtotal: Double,
        discount: Double,
        shippingFee: Double,
        totalAmount: Double,
        notes: String?
    ): Result<String> {
        var path = "users/$userId/orders"
        return try {
            val uid = requireUserId(userId)
            require(cartItems.isNotEmpty()) { "حقيبة التسوق فارغة" }
            val cleanName = recipientName.trim()
            val cleanPhone = phone.trim()
            val cleanCity = city.trim()
            val cleanAddress = addressLine.trim()
            require(cleanName.length >= 2) { "يرجى إدخال اسم المستلم (حرفان على الأقل)" }
            require(cleanPhone.length >= 6) { "يرجى إدخال رقم موبايل مصري صحيح" }
            require(cleanCity.length >= 2) { "يرجى اختيار المحافظة" }
            require(cleanAddress.length >= 4) { "يرجى إدخال العنوان التفصيلي" }

            val orderNumber = "RNQ-${(1000..9999).random()}"
            val itemsSummary = cartItems.take(50).map { item ->
                "${item.productTitle} (${item.variantLabel}) × ${item.quantity}"
            }
            val totalUnits = cartItems.sumOf { it.quantity }.coerceIn(1L, 500L)

            val orderRef = db.collection("users").document(uid)
                .collection("orders").document()
            path = orderRef.path

            val orderPayload = mapOf(
                "userId" to uid,
                "orderNumber" to orderNumber,
                "recipientName" to cleanName.take(80),
                "phone" to cleanPhone.take(30),
                "city" to cleanCity.take(60),
                "addressLine" to cleanAddress.take(200),
                "paymentMethod" to paymentMethod.code,
                "promoCode" to promoCode?.trim()?.takeIf { it.isNotEmpty() }?.take(30),
                "subtotal" to subtotal,
                "discount" to discount,
                "shippingFee" to shippingFee,
                "totalAmount" to totalAmount,
                "itemCount" to totalUnits,
                "itemsSummary" to itemsSummary,
                "status" to OrderStatus.CONFIRMED.code,
                "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(orderRef, orderPayload)
            cartItems.forEach { cartItem ->
                if (cartItem.id.isNotBlank()) {
                    val cartRef = db.collection("users").document(uid)
                        .collection("cartItems").document(cartItem.id)
                    batch.delete(cartRef)
                }
            }
            val profileRef = db.collection("users").document(uid)
            val profileSnap = profileRef.get().await()
            if (profileSnap.exists()) {
                batch.update(
                    profileRef,
                    mapOf(
                        "displayName" to cleanName.take(80),
                        "phone" to cleanPhone.take(30),
                        "city" to cleanCity.take(60),
                        "addressLine" to cleanAddress.take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(orderNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(userId: String, orderId: String): Result<Unit> {
        var path = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId(userId)
            require(orderId.isNotBlank()) { "معرّف الطلب غير صالح" }
            val orderRef = db.collection("users").document(uid)
                .collection("orders").document(orderId)
            path = orderRef.path
            orderRef.update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "mamhmoudessam112233@gmail.com"
    }
}
