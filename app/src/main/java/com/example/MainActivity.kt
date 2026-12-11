package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.CatalogDataSource
import com.example.ui.MainFeatureShell
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.RawnaqTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                RawnaqTheme {
                    AppContent()
                }
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    // Without google-services.json Firebase is never initialized, and touching
    // Firebase.auth would crash the app on launch. In that case show the
    // storefront in guest preview mode using the built-in catalog instead.
    val firebaseReady = remember(context) {
        FirebaseApp.getApps(context).isNotEmpty()
    }
    if (!firebaseReady) {
        GuestPreviewContent()
        return
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            MainFeatureShell(
                currentUserId = uid,
                displayName = user.displayName ?: "عميلة رونق",
                email = user.email,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun GuestPreviewContent() {
    var favoriteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    HomeScreen(
        products = CatalogDataSource.products,
        categories = CatalogDataSource.defaultCategories,
        favoriteIds = favoriteIds,
        customerName = "ضيفة رونق",
        isAdmin = false,
        onOpenDashboardClick = {},
        onCategoryClick = {},
        onExploreAllClick = {},
        onProductClick = {},
        onToggleFavorite = { product ->
            favoriteIds = if (product.id in favoriteIds) {
                favoriteIds - product.id
            } else {
                favoriteIds + product.id
            }
        },
        onQuickAddToCart = {},
        onApplyPromoClick = {}
    )
}
