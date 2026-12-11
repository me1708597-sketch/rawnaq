package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CatalogDataSource
import com.example.model.CatalogCategory
import com.example.model.CatalogProduct
import com.example.ui.components.ProductArtworkImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    products: List<CatalogProduct>,
    categories: List<CatalogCategory>,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSaveProduct: (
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
    ) -> Unit,
    onQuickUpdatePrice: (product: CatalogProduct, newPrice: Double, newOriginalPrice: Double?) -> Unit,
    onToggleVisibility: (product: CatalogProduct, active: Boolean) -> Unit,
    onDeleteProduct: (CatalogProduct) -> Unit,
    onSaveCategory: (
        existingId: String?,
        title: String,
        subtitle: String,
        accentHex: Long,
        imageBase64: String?,
        active: Boolean,
        onSaved: (String) -> Unit
    ) -> Unit,
    onToggleCategoryVisibility: (category: CatalogCategory, active: Boolean) -> Unit,
    onDeleteCategory: (CatalogCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }

    var editingProduct by remember { mutableStateOf<CatalogProduct?>(null) }
    var showCreateProductSheet by remember { mutableStateOf(false) }
    var quickPriceTarget by remember { mutableStateOf<CatalogProduct?>(null) }
    var deleteProductTarget by remember { mutableStateOf<CatalogProduct?>(null) }

    var editingCategory by remember { mutableStateOf<CatalogCategory?>(null) }
    var showCreateCategorySheet by remember { mutableStateOf(false) }
    var deleteCategoryTarget by remember { mutableStateOf<CatalogCategory?>(null) }

    val filteredProducts = remember(products, searchQuery, selectedCategoryId) {
        val q = searchQuery.trim()
        products.filter { item ->
            val matchCat = selectedCategoryId == null || item.categoryId == selectedCategoryId
            val matchQuery = q.isBlank() ||
                item.title.contains(q, ignoreCase = true) ||
                item.brand.contains(q, ignoreCase = true) ||
                item.categoryTitle.contains(q, ignoreCase = true)
            matchCat && matchQuery
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "لوحة تحكم المتجر",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع"
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (selectedTab == 0) {
                        showCreateProductSheet = true
                    } else {
                        showCreateCategorySheet = true
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("admin_add_product_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "إضافة")
                    Text(
                        text = if (selectedTab == 0) "صنف جديد" else "قسم جديد",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // KPI Summary Cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminMetricCard(
                    title = "الأصناف",
                    value = "${products.size}",
                    icon = Icons.Filled.Inventory2,
                    modifier = Modifier.weight(1f)
                )
                AdminMetricCard(
                    title = "الأقسام",
                    value = "${categories.size}",
                    icon = Icons.Filled.Category,
                    modifier = Modifier.weight(1f)
                )
                val avgPrice = if (products.isNotEmpty()) products.map { it.price }.average() else 0.0
                AdminMetricCard(
                    title = "متوسط السعر",
                    value = CatalogDataSource.formatSar(avgPrice),
                    icon = Icons.Filled.PriceChange,
                    modifier = Modifier.weight(1.3f)
                )
            }

            // Quick Action Buttons Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showCreateProductSheet = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("admin_quick_add_product_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة صنف وسعر", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }

                FilledTonalButton(
                    onClick = { showCreateCategorySheet = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("admin_quick_add_category_button")
                ) {
                    Icon(Icons.Filled.Category, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة قسم جديد", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }

            // 2-Tab Bar: Items/Products vs Categories
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("الأصناف (${products.size})") },
                    modifier = Modifier.testTag("admin_tab_products")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("الأقسام (${categories.size})") },
                    modifier = Modifier.testTag("admin_tab_categories")
                )
            }

            if (selectedTab == 0) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحثي عن صنف أو قسم...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("admin_search_input")
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategoryId == null,
                            onClick = { selectedCategoryId = null },
                            label = { Text("الكل (${products.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = {
                                selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                            },
                            label = { Text(cat.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredProducts, key = { it.id }) { product ->
                        AdminProductRowCard(
                            product = product,
                            onEditClick = { editingProduct = product },
                            onQuickPriceClick = { quickPriceTarget = product },
                            onToggleVisibility = { active -> onToggleVisibility(product, active) },
                            onDeleteClick = { deleteProductTarget = product }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(categories, key = { it.id }) { category ->
                        val itemCount = products.count { it.categoryId == category.id }
                        AdminCategoryRowCard(
                            category = category,
                            itemCount = itemCount,
                            isBuiltIn = CatalogDataSource.defaultCategories.any { it.id == category.id },
                            onEditClick = { editingCategory = category },
                            onToggleVisibility = { active -> onToggleCategoryVisibility(category, active) },
                            onDeleteClick = { deleteCategoryTarget = category }
                        )
                    }
                }
            }
        }
    }

    if (showCreateProductSheet || editingProduct != null) {
        AdminProductEditorSheet(
            initialProduct = editingProduct,
            categories = categories,
            isSubmitting = isSubmitting,
            onDismiss = {
                showCreateProductSheet = false
                editingProduct = null
            },
            onRequestAddCategory = { showCreateCategorySheet = true },
            onSave = { title, brand, catId, price, origPrice, badge, desc, highlights, variants, imgB64, tip, featured, active ->
                onSaveProduct(
                    editingProduct?.id,
                    title,
                    brand,
                    catId,
                    price,
                    origPrice,
                    badge,
                    desc,
                    highlights,
                    variants,
                    imgB64,
                    tip,
                    featured,
                    active
                ) {
                    showCreateProductSheet = false
                    editingProduct = null
                }
            }
        )
    }

    if (showCreateCategorySheet || editingCategory != null) {
        AdminCategoryEditorSheet(
            initialCategory = editingCategory,
            isSubmitting = isSubmitting,
            onDismiss = {
                showCreateCategorySheet = false
                editingCategory = null
            },
            onSave = { title, subtitle, accentHex, imgB64, active ->
                onSaveCategory(
                    editingCategory?.id,
                    title,
                    subtitle,
                    accentHex,
                    imgB64,
                    active
                ) {
                    showCreateCategorySheet = false
                    editingCategory = null
                }
            }
        )
    }

    quickPriceTarget?.let { target ->
        QuickPriceDialog(
            product = target,
            isSubmitting = isSubmitting,
            onDismiss = { quickPriceTarget = null },
            onSavePrice = { newPrice, newOriginal ->
                onQuickUpdatePrice(target, newPrice, newOriginal)
                quickPriceTarget = null
            }
        )
    }

    deleteProductTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteProductTarget = null },
            title = { Text("حذف الصنف من السحابة") },
            text = { Text("هل تريدين حذف «${target.title}»؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(target)
                        deleteProductTarget = null
                    }
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteProductTarget = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    deleteCategoryTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCategoryTarget = null },
            title = { Text("حذف القسم") },
            text = { Text("هل تريدين حذف قسم «${target.title}»؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(target)
                        deleteCategoryTarget = null
                    }
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCategoryTarget = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun AdminMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminProductRowCard(
    product: CatalogProduct,
    onEditClick: () -> Unit,
    onQuickPriceClick: () -> Unit,
    onToggleVisibility: (Boolean) -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_product_row_${product.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(72.dp)) {
                    ProductArtworkImage(
                        imageRes = product.imageRes,
                        imageBase64 = product.imageBase64,
                        contentDescription = product.title,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                    )
                    if (!product.imageBase64.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(3.dp)
                        ) {
                            Text(
                                text = "مرفوعة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = product.categoryTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Switch(
                            checked = product.active,
                            onCheckedChange = onToggleVisibility,
                            modifier = Modifier.testTag("admin_visibility_${product.id}")
                        )
                    }

                    Text(
                        text = product.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = CatalogDataSource.formatSar(product.price),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (product.originalPrice != null) {
                            Text(
                                text = CatalogDataSource.formatSar(product.originalPrice),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onQuickPriceClick,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("admin_price_btn_${product.id}")
                ) {
                    Icon(Icons.Filled.PriceChange, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تعديل السعر", style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = onEditClick,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("admin_edit_btn_${product.id}")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تعديل كامل", style = MaterialTheme.typography.labelMedium)
                }

                if (product.cloudManaged) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("admin_delete_btn_${product.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "حذف الصنف",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCategoryRowCard(
    category: CatalogCategory,
    itemCount: Int,
    isBuiltIn: Boolean,
    onEditClick: () -> Unit,
    onToggleVisibility: (Boolean) -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_category_row_${category.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProductArtworkImage(
                imageRes = category.imageRes,
                imageBase64 = category.imageBase64,
                contentDescription = category.title,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = category.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$itemCount صنف مرتبط",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Switch(
                    checked = category.active,
                    onCheckedChange = onToggleVisibility
                )
                Row {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "تعديل القسم",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (!isBuiltIn && category.cloudManaged) {
                        IconButton(onClick = onDeleteClick) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "حذف القسم",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}
