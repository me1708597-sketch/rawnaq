package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatalogDataSource
import com.example.model.CartItem
import com.example.model.CatalogProduct
import com.example.model.PaymentMethod
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.CartPricingSummary
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ProductArtworkImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    cartState: UiState<List<CartItem>>,
    catalogProducts: List<CatalogProduct>,
    pricing: CartPricingSummary,
    profile: UserProfile?,
    fallbackName: String,
    isSubmitting: Boolean,
    onExploreClick: () -> Unit,
    onProductClick: (String) -> Unit,
    onUpdateQuantity: (cartItemId: String, newQuantity: Int) -> Unit,
    onRemoveItem: (cartItemId: String) -> Unit,
    onApplyPromo: (String) -> Unit,
    onPlaceOrder: (
        recipientName: String,
        phone: String,
        city: String,
        addressLine: String,
        paymentMethod: PaymentMethod,
        notes: String?,
        onConfirmed: (String) -> Unit
    ) -> Unit,
    onViewOrdersClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var promoInput by remember(pricing.appliedPromoCode) {
        mutableStateOf(pricing.appliedPromoCode.orEmpty())
    }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var confirmedOrderNumber by remember { mutableStateOf<String?>(null) }

    when (cartState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            EmptyStateView(
                icon = Icons.Filled.ErrorOutline,
                title = "تعذر تحميل حقيبة التسوق",
                subtitle = cartState.message,
                modifier = modifier.fillMaxSize()
            )
        }
        is UiState.Success -> {
            val items = cartState.data
            if (items.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.ShoppingBag,
                    title = stringResource(R.string.empty_cart_title),
                    subtitle = stringResource(R.string.empty_cart_subtitle),
                    actionLabel = "ابدئي التسوق الآن",
                    onActionClick = onExploreClick,
                    modifier = modifier.fillMaxSize()
                )
            } else {
                Column(modifier = modifier.fillMaxSize()) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        // Free shipping progress banner
                        item {
                            val afterDiscount = (pricing.subtotal - pricing.discount).coerceAtLeast(0.0)
                            val remaining = (CatalogDataSource.FREE_SHIPPING_THRESHOLD - afterDiscount).coerceAtLeast(0.0)
                            val progress = (afterDiscount / CatalogDataSource.FREE_SHIPPING_THRESHOLD).toFloat().coerceIn(0f, 1f)

                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocalShipping,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary
                                        )
                                        Text(
                                            text = if (remaining <= 0.0) {
                                                "تهانينا! حصلتِ على شحن مجاني لهذا الطلب"
                                            } else {
                                                "أضيفي منتجات بقيمة ${CatalogDataSource.formatSar(remaining)} للحصول على شحن مجاني"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = MaterialTheme.colorScheme.tertiary,
                                        trackColor = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }

                        items(items, key = { it.id }) { cartItem ->
                            CartItemRow(
                                item = cartItem,
                                catalogProducts = catalogProducts,
                                onClick = { onProductClick(cartItem.productId) },
                                onDecrease = {
                                    onUpdateQuantity(cartItem.id, (cartItem.quantity - 1).toInt())
                                },
                                onIncrease = {
                                    onUpdateQuantity(cartItem.id, (cartItem.quantity + 1).toInt())
                                },
                                onRemove = { onRemoveItem(cartItem.id) }
                            )
                        }

                        // Promo Code Input
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = promoInput,
                                        onValueChange = { promoInput = it },
                                        label = { Text("كود الخصم (مثل MISR15)") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("promo_code_input")
                                    )
                                    Button(
                                        onClick = { onApplyPromo(promoInput) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(52.dp)
                                            .testTag("apply_promo_button")
                                    ) {
                                        Text(if (pricing.appliedPromoCode != null && promoInput.trim().isEmpty()) "إزالة" else "تطبيق")
                                    }
                                }
                            }
                        }

                        // Price Breakdown Card
                        item {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SummaryRow("المجموع الفرعي (${pricing.totalItemCount} قطع)", CatalogDataSource.formatSar(pricing.subtotal))
                                    if (pricing.discount > 0.0) {
                                        SummaryRow(
                                            "الخصم (${pricing.appliedPromoCode.orEmpty()})",
                                            "- ${CatalogDataSource.formatSar(pricing.discount)}",
                                            highlight = true
                                        )
                                    }
                                    SummaryRow(
                                        "رسوم التوصيل",
                                        if (pricing.shippingFee == 0.0) "مجاني" else CatalogDataSource.formatSar(pricing.shippingFee),
                                        highlight = pricing.shippingFee == 0.0
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "الإجمالي المستحق",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = CatalogDataSource.formatSar(pricing.totalAmount),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Sticky Checkout Button Bar
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        shadowElevation = 6.dp
                    ) {
                        Button(
                            onClick = { showCheckoutSheet = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .height(54.dp)
                                .testTag("checkout_open_button")
                        ) {
                            Text(
                                text = "${stringResource(R.string.checkout_cta)} • ${CatalogDataSource.formatSar(pricing.totalAmount)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCheckoutSheet) {
        CheckoutModalSheet(
            profile = profile,
            fallbackName = fallbackName,
            pricing = pricing,
            isSubmitting = isSubmitting,
            onDismiss = { showCheckoutSheet = false },
            onConfirmOrder = { name, phone, city, address, paymentMethod, notes ->
                onPlaceOrder(name, phone, city, address, paymentMethod, notes) { orderNumber ->
                    showCheckoutSheet = false
                    confirmedOrderNumber = orderNumber
                }
            }
        )
    }

    if (confirmedOrderNumber != null) {
        AlertDialog(
            onDismissRequest = { confirmedOrderNumber = null },
            icon = {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = { Text("تم تأكيد طلبك بنجاح") },
            text = {
                Text(
                    "شكراً لتسوقك من متجر رونق! رقم طلبك هو ${confirmedOrderNumber}. يمكنك متابعة حالة التجهيز والشحن من صفحة الطلبات."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmedOrderNumber = null
                        onViewOrdersClick()
                    }
                ) {
                    Text("متابعة طلباتي")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmedOrderNumber = null }) {
                    Text("إغلاق")
                }
            }
        )
    }
}

@Composable
private fun CartItemRow(
    item: CartItem,
    catalogProducts: List<CatalogProduct>,
    onClick: () -> Unit,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onRemove: () -> Unit
) {
    val catalogProduct = CatalogDataSource.findById(item.productId, catalogProducts)
    val imageRes = catalogProduct?.imageRes ?: CatalogDataSource.defaultDrawableForCategoryId(item.category)

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductArtworkImage(
                imageRes = imageRes,
                imageBase64 = catalogProduct?.imageBase64,
                contentDescription = item.productTitle,
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(12.dp))
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = item.productTitle,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .testTag("cart_remove_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "حذف من الحقيبة",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Text(
                    text = item.variantLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = CatalogDataSource.formatSar(item.unitPrice * item.quantity),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onDecrease,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .testTag("cart_qty_minus_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = "تقليل الكمية",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "${item.quantity}",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = onIncrease,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .testTag("cart_qty_plus_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "زيادة الكمية",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            color = if (highlight) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CheckoutModalSheet(
    profile: UserProfile?,
    fallbackName: String,
    pricing: CartPricingSummary,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirmOrder: (
        recipientName: String,
        phone: String,
        city: String,
        addressLine: String,
        paymentMethod: PaymentMethod,
        notes: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var recipientName by remember(profile) {
        mutableStateOf(profile?.displayName?.ifBlank { fallbackName } ?: fallbackName)
    }
    var phone by remember(profile) { mutableStateOf(profile?.phone.orEmpty()) }
    var selectedCity by remember(profile) {
        mutableStateOf(profile?.city?.ifBlank { CatalogDataSource.deliveryCities.first() } ?: CatalogDataSource.deliveryCities.first())
    }
    var addressLine by remember(profile) { mutableStateOf(profile?.addressLine.orEmpty()) }
    var selectedPayment by remember { mutableStateOf(PaymentMethod.CASH_ON_DELIVERY) }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "تفاصيل التوصيل والدفع",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = recipientName,
                onValueChange = { recipientName = it },
                label = { Text("اسم المستلم") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_name_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("رقم الموبايل (مثال: 01012345678)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_phone_input")
            )

            Text(
                text = "المحافظة",
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CatalogDataSource.deliveryCities.forEach { city ->
                    FilterChip(
                        selected = selectedCity == city,
                        onClick = { selectedCity = city },
                        label = { Text(city) }
                    )
                }
            }

            OutlinedTextField(
                value = addressLine,
                onValueChange = { addressLine = it },
                label = { Text("العنوان التفصيلي (المنطقة، الشارع، رقم العقار)") },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_address_input")
            )

            Text(
                text = "طريقة الدفع",
                style = MaterialTheme.typography.labelLarge
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMethod.entries.forEach { method ->
                    val isSelected = method == selectedPayment
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedPayment = method }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedPayment = method }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(method.arabicLabel, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    method.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات إضافية للمندوب (اختياري)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onConfirmOrder(
                        recipientName,
                        phone,
                        selectedCity,
                        addressLine,
                        selectedPayment,
                        notes.takeIf { it.isNotBlank() }
                    )
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("checkout_confirm_order_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = "تأكيد الطلب • ${CatalogDataSource.formatSar(pricing.totalAmount)}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
