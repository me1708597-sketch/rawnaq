package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CatalogDataSource
import com.example.model.CatalogCategory
import com.example.model.CatalogProduct
import com.example.ui.components.ProductArtworkImage
import com.example.util.ImageUtils
import kotlinx.coroutines.launch

@Composable
fun QuickPriceDialog(
    product: CatalogProduct,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSavePrice: (newPrice: Double, newOriginalPrice: Double?) -> Unit
) {
    var priceText by remember(product.id) { mutableStateOf(product.price.toInt().toString()) }
    var origText by remember(product.id) {
        mutableStateOf(product.originalPrice?.toInt()?.toString().orEmpty())
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل سعر الصنف") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("السعر الحالي (ج.م)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_price_input")
                )
                OutlinedTextField(
                    value = origText,
                    onValueChange = { origText = it },
                    label = { Text("السعر قبل الخصم (اختياري)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    val parsedPrice = priceText.trim().toDoubleOrNull()
                    val parsedOrig = origText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    if (parsedPrice == null || parsedPrice <= 0.0) {
                        errorText = "أدخلي سعراً صحيحاً أكبر من صفر"
                    } else if (origText.trim().isNotEmpty() && (parsedOrig == null || parsedOrig <= 0.0)) {
                        errorText = "السعر قبل الخصم غير صالح"
                    } else {
                        onSavePrice(parsedPrice, parsedOrig)
                    }
                },
                modifier = Modifier.testTag("quick_price_save_button")
            ) {
                Text("حفظ السعر")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminProductEditorSheet(
    initialProduct: CatalogProduct?,
    categories: List<CatalogCategory>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onRequestAddCategory: () -> Unit,
    onSave: (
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
        active: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val fallbackCatId = categories.firstOrNull()?.id ?: "FASHION"
    var title by remember(initialProduct) { mutableStateOf(initialProduct?.title.orEmpty()) }
    var brand by remember(initialProduct) { mutableStateOf(initialProduct?.brand ?: "رونق مصر") }
    var categoryId by remember(initialProduct, categories) {
        mutableStateOf(
            initialProduct?.categoryId?.takeIf { id -> categories.any { it.id == id } } ?: fallbackCatId
        )
    }
    var priceText by remember(initialProduct) {
        mutableStateOf(initialProduct?.price?.toInt()?.toString().orEmpty())
    }
    var origPriceText by remember(initialProduct) {
        mutableStateOf(initialProduct?.originalPrice?.toInt()?.toString().orEmpty())
    }
    var badge by remember(initialProduct) { mutableStateOf(initialProduct?.badge.orEmpty()) }
    var variantsText by remember(initialProduct) {
        mutableStateOf(initialProduct?.variants?.joinToString("، ") ?: "S، M، L")
    }
    var description by remember(initialProduct) { mutableStateOf(initialProduct?.description.orEmpty()) }
    var highlightsText by remember(initialProduct) {
        mutableStateOf(initialProduct?.highlights?.joinToString("\n").orEmpty())
    }
    var usageTip by remember(initialProduct) { mutableStateOf(initialProduct?.usageTip.orEmpty()) }
    var featured by remember(initialProduct) { mutableStateOf(initialProduct?.featured ?: true) }
    var active by remember(initialProduct) { mutableStateOf(initialProduct?.active ?: true) }
    var imageBase64 by remember(initialProduct) { mutableStateOf(initialProduct?.imageBase64) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    isProcessingImage = true
                    val encoded = ImageUtils.encodeUriToBase64(context, uri)
                    isProcessingImage = false
                    if (encoded != null) {
                        imageBase64 = encoded
                        validationError = null
                    } else {
                        validationError = "تعذر قراءة الصورة المختارة، جربي صورة أخرى"
                    }
                }
            }
        }
    )

    val selectedCatDrawable = categories.firstOrNull { it.id == categoryId }?.imageRes
        ?: CatalogDataSource.defaultDrawableForCategoryId(categoryId)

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
                text = if (initialProduct == null) "إضافة صنف جديد للمتجر" else "تعديل الصنف والأسعار",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            // Image Upload Preview & Photo Picker
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(enabled = !isProcessingImage) {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        ProductArtworkImage(
                            imageRes = selectedCatDrawable,
                            imageBase64 = imageBase64,
                            contentDescription = "معاينة صورة الصنف",
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isProcessingImage) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessingImage,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_upload_image_button")
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("اختيار صورة من المعرض")
                        }
                        if (!imageBase64.isNullOrBlank()) {
                            TextButton(
                                onClick = { imageBase64 = null },
                                modifier = Modifier.align(Alignment.Start)
                            ) {
                                Text("إزالة الصورة المرفوعة", color = MaterialTheme.colorScheme.error)
                            }
                        } else {
                            Text(
                                text = "يتم ضغط الصورة ومزامنتها تلقائياً مع المتجر",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("اسم الصنف / المنتج") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_editor_title")
            )

            OutlinedTextField(
                value = brand,
                onValueChange = { brand = it },
                label = { Text("العلامة التجارية") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "القسم", style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = onRequestAddCategory) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إضافة قسم جديد")
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = categoryId == cat.id,
                        onClick = { categoryId = cat.id },
                        label = { Text(cat.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("السعر (ج.م)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_editor_price")
                )
                OutlinedTextField(
                    value = origPriceText,
                    onValueChange = { origPriceText = it },
                    label = { Text("قبل الخصم (ج.م)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = badge,
                onValueChange = { badge = it },
                label = { Text("شارة مميزة (مثال: جديد، عرض خاص)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = variantsText,
                onValueChange = { variantsText = it },
                label = { Text("المقاسات أو الدرجات (مفصولة بفاصلة)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("وصف الصنف") },
                minLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_editor_description")
            )

            OutlinedTextField(
                value = highlightsText,
                onValueChange = { highlightsText = it },
                label = { Text("أبرز المميزات (ميزة في كل سطر)") },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = usageTip,
                onValueChange = { usageTip = it },
                label = { Text("نصيحة الاستخدام أو العناية") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("عرض في مختارات الصفحة الرئيسية", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = featured, onCheckedChange = { featured = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("إظهار الصنف للعملاء في المتجر", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = active, onCheckedChange = { active = it })
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val parsedPrice = priceText.trim().toDoubleOrNull()
                    val parsedOrig = origPriceText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val parsedVariants = variantsText.split(",", "،")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                    val parsedHighlights = highlightsText.lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }

                    when {
                        title.trim().length < 2 -> validationError = "يرجى إدخال اسم الصنف (حرفان على الأقل)"
                        brand.trim().isEmpty() -> validationError = "يرجى إدخال العلامة التجارية"
                        parsedPrice == null || parsedPrice <= 0.0 -> validationError = "يرجى إدخال سعر صحيح بالجنيه المصري"
                        description.trim().length < 2 -> validationError = "يرجى إدخال وصف الصنف"
                        parsedVariants.isEmpty() -> validationError = "أضيفي خياراً واحداً على الأقل"
                        else -> {
                            validationError = null
                            onSave(
                                title.trim(),
                                brand.trim(),
                                categoryId,
                                parsedPrice,
                                parsedOrig,
                                badge.trim().takeIf { it.isNotEmpty() },
                                description.trim(),
                                parsedHighlights,
                                parsedVariants,
                                imageBase64,
                                usageTip.trim(),
                                featured,
                                active
                            )
                        }
                    }
                },
                enabled = !isSubmitting && !isProcessingImage,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("admin_editor_save_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = if (initialProduct == null) "نشر الصنف في المتجر" else "حفظ التعديلات",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCategoryEditorSheet(
    initialCategory: CatalogCategory?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        subtitle: String,
        accentHex: Long,
        imageBase64: String?,
        active: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(initialCategory) { mutableStateOf(initialCategory?.title.orEmpty()) }
    var subtitle by remember(initialCategory) { mutableStateOf(initialCategory?.subtitle.orEmpty()) }
    var accentHex by remember(initialCategory) {
        mutableLongStateOf(initialCategory?.accentHex ?: CatalogDataSource.categoryAccentPresets.first())
    }
    var imageBase64 by remember(initialCategory) { mutableStateOf(initialCategory?.imageBase64) }
    var active by remember(initialCategory) { mutableStateOf(initialCategory?.active ?: true) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    isProcessingImage = true
                    val encoded = ImageUtils.encodeUriToBase64(context, uri)
                    isProcessingImage = false
                    if (encoded != null) {
                        imageBase64 = encoded
                        validationError = null
                    } else {
                        validationError = "تعذر قراءة الصورة المختارة"
                    }
                }
            }
        }
    )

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
                text = if (initialCategory == null) "إضافة قسم جديد" else "تعديل بيانات القسم",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(accentHex).copy(alpha = 0.15f))
                            .clickable(enabled = !isProcessingImage) {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        ProductArtworkImage(
                            imageRes = initialCategory?.imageRes
                                ?: CatalogDataSource.defaultDrawableForCategoryId("OTHER"),
                            imageBase64 = imageBase64,
                            contentDescription = "صورة القسم",
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isProcessingImage) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp))
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessingImage,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("admin_category_upload_image_button")
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("رفع صورة القسم")
                        }
                        if (!imageBase64.isNullOrBlank()) {
                            TextButton(onClick = { imageBase64 = null }) {
                                Text("إزالة الصورة", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("اسم القسم (مثال: عطور، إكسسوارات)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_category_title_input")
            )

            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = { Text("وصف مختصر للقسم") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text(text = "لون تمييز القسم", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CatalogDataSource.categoryAccentPresets.forEach { preset ->
                    val isSelected = accentHex == preset
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(preset))
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.White,
                                shape = CircleShape
                            )
                            .clickable { accentHex = preset },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("إظهار القسم في المتجر", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = active, onCheckedChange = { active = it })
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    if (title.trim().length < 2) {
                        validationError = "يرجى إدخال اسم القسم (حرفان على الأقل)"
                    } else {
                        validationError = null
                        onSave(
                            title.trim(),
                            subtitle.trim().ifBlank { "تشكيلة مختارة بعناية" },
                            accentHex,
                            imageBase64,
                            active
                        )
                    }
                },
                enabled = !isSubmitting && !isProcessingImage,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_category_save_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = if (initialCategory == null) "إضافة القسم للمتجر" else "حفظ تعديلات القسم",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
