package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProductCategory(
    val code: String,
    val arabicTitle: String,
    val subtitle: String
) {
    FASHION("FASHION", "الملابس الجاهزة", "أزياء يومية ومسائية أنيقة"),
    MAKEUP("MAKEUP", "المكياج", "إطلالة مشرقة وثبات يدوم"),
    BEAUTY_TOOLS("BEAUTY_TOOLS", "أدوات التجميل", "فرش وأدوات عناية احترافية"),
    HEALTH("HEALTH", "الصحة والعناية", "فيتامينات، سيروم وزيوت طبيعية");

    companion object {
        fun fromCode(raw: String?): ProductCategory =
            entries.firstOrNull { it.name == raw || it.code == raw } ?: FASHION
    }
}

enum class OrderStatus(
    val code: String,
    val arabicLabel: String
) {
    CONFIRMED("CONFIRMED", "مؤكد"),
    PREPARING("PREPARING", "قيد التجهيز"),
    SHIPPED("SHIPPED", "تم الشحن"),
    DELIVERED("DELIVERED", "تم التوصيل"),
    CANCELLED("CANCELLED", "ملغي");

    companion object {
        fun fromCode(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw || it.code == raw } ?: CONFIRMED
    }
}

enum class PaymentMethod(
    val code: String,
    val arabicLabel: String,
    val description: String
) {
    CASH_ON_DELIVERY("CASH_ON_DELIVERY", "الدفع عند الاستلام", "ادفع نقداً لمندوب الشحن داخل مصر"),
    INSTAPAY_WALLET("INSTAPAY_WALLET", "إنستا باي / فودافون كاش", "تحويل فوري عبر InstaPay أو المحافظ المصرية"),
    CARD_ON_DELIVERY("CARD_ON_DELIVERY", "بطاقة بنكية عند الاستلام", "الدفع ببطاقة ميزة أو فيزا عند الاستلام");

    companion object {
        fun fromCode(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw || it.code == raw } ?: CASH_ON_DELIVERY
    }
}

data class CatalogCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentHex: Long,
    @DrawableRes val imageRes: Int,
    val imageBase64: String? = null,
    val active: Boolean = true,
    val sortOrder: Int = 0,
    val cloudManaged: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class StoreCategory(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val accentHex: Long = 0xFF8E3B4E,
    val imageBase64: String? = null,
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CatalogProduct(
    val id: String,
    val title: String,
    val brand: String,
    val category: ProductCategory,
    val categoryId: String = category.code,
    val categoryTitle: String = category.arabicTitle,
    val price: Double,
    val originalPrice: Double? = null,
    val rating: Double,
    val reviewCount: Int,
    val badge: String? = null,
    val description: String,
    val highlights: List<String>,
    val variants: List<String>,
    val variantSwatches: List<Long> = emptyList(),
    val accentHex: Long,
    @DrawableRes val imageRes: Int,
    val imageBase64: String? = null,
    val usageTip: String,
    val featured: Boolean = false,
    val active: Boolean = true,
    val cloudManaged: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class StoreProduct(
    @DocumentId val id: String = "",
    val title: String = "",
    val brand: String = "",
    val category: String = ProductCategory.FASHION.code,
    val price: Double = 0.0,
    val originalPrice: Double? = null,
    val rating: Double = 4.8,
    val reviewCount: Long = 0L,
    val badge: String? = null,
    val description: String = "",
    val highlights: List<String> = emptyList(),
    val variants: List<String> = emptyList(),
    val imageBase64: String? = null,
    val usageTip: String = "",
    val featured: Boolean = false,
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val phone: String? = null,
    val city: String? = null,
    val addressLine: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val category: String = ProductCategory.FASHION.code,
    val variantLabel: String = "",
    val unitPrice: Double = 0.0,
    val quantity: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val category: String = ProductCategory.FASHION.code,
    val unitPrice: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val recipientName: String = "",
    val phone: String = "",
    val city: String = "",
    val addressLine: String = "",
    val paymentMethod: String = PaymentMethod.CASH_ON_DELIVERY.code,
    val promoCode: String? = null,
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val shippingFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val itemCount: Long = 1L,
    val itemsSummary: List<String> = emptyList(),
    val status: String = OrderStatus.CONFIRMED.code,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
