package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatalogDataSource
import com.example.model.CatalogProduct
import com.example.model.FavoriteItem
import com.example.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ProductCard

@Composable
fun FavoritesScreen(
    favoritesState: UiState<List<FavoriteItem>>,
    catalogProducts: List<CatalogProduct>,
    onExploreClick: () -> Unit,
    onProductClick: (String) -> Unit,
    onToggleFavorite: (CatalogProduct) -> Unit,
    onQuickAddToCart: (CatalogProduct) -> Unit,
    modifier: Modifier = Modifier
) {
    when (favoritesState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            EmptyStateView(
                icon = Icons.Filled.ErrorOutline,
                title = "تعذر تحميل المفضلة",
                subtitle = favoritesState.message,
                modifier = modifier.fillMaxSize()
            )
        }
        is UiState.Success -> {
            val favoriteProducts = favoritesState.data.mapNotNull { fav ->
                CatalogDataSource.findById(fav.productId, catalogProducts)
            }
            if (favoriteProducts.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.FavoriteBorder,
                    title = stringResource(R.string.empty_favorites_title),
                    subtitle = stringResource(R.string.empty_favorites_subtitle),
                    actionLabel = "تصفحي المتجر",
                    onActionClick = onExploreClick,
                    modifier = modifier.fillMaxSize()
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 164.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = modifier.fillMaxSize()
                ) {
                    items(favoriteProducts, key = { it.id }) { product ->
                        ProductCard(
                            product = product,
                            isFavorite = true,
                            onProductClick = { onProductClick(product.id) },
                            onFavoriteClick = { onToggleFavorite(product) },
                            onQuickAddClick = { onQuickAddToCart(product) }
                        )
                    }
                }
            }
        }
    }
}
