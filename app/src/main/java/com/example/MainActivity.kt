package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.ShopViewModel
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppFrame()
            }
        }
    }
}

@Composable
fun MainAppFrame() {
    val viewModel: ShopViewModel = viewModel()
    val currentScreen by viewModel.currentScreen.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Keep track of the last active bottom navigation bar tab so we can return cleanly from Details screen
    var lastBottomTab by remember { mutableStateOf("home") }

    // Synchronize bottom tab category state clicks
    LaunchedEffect(currentScreen) {
        if (currentScreen in listOf("home", "cart", "orders", "profile")) {
            lastBottomTab = currentScreen
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            // Render standard M3 Bottom Navigation if the user session is active and we aren't in Detail views
            if (currentUser != null && currentScreen != "product_details") {
                NavigationBar(
                    modifier = Modifier.testTag("bottom_nav_bar")
                ) {
                    // 1. Home Tab
                    NavigationBarItem(
                        selected = currentScreen == "home",
                        onClick = { viewModel.navigateTo("home") },
                        icon = {
                            Icon(
                                imageVector = if (currentScreen == "home") Icons.Default.Home else Icons.Outlined.Home,
                                contentDescription = "Home"
                            )
                        },
                        label = { Text("Home") },
                        modifier = Modifier.testTag("nav_item_home")
                    )

                    // 2. Cart Tab
                    NavigationBarItem(
                        selected = currentScreen == "cart",
                        onClick = { viewModel.navigateTo("cart") },
                        icon = {
                            Icon(
                                imageVector = if (currentScreen == "cart") Icons.Default.ShoppingCart else Icons.Outlined.ShoppingCart,
                                contentDescription = "Cart"
                            )
                        },
                        label = { Text("Cart") },
                        modifier = Modifier.testTag("nav_item_cart")
                    )

                    // 3. Orders Tab
                    NavigationBarItem(
                        selected = currentScreen == "orders",
                        onClick = { viewModel.navigateTo("orders") },
                        icon = {
                            Icon(
                                imageVector = if (currentScreen == "orders") Icons.Default.ReceiptLong else Icons.Outlined.ReceiptLong,
                                contentDescription = "Orders"
                            )
                        },
                        label = { Text("Orders") },
                        modifier = Modifier.testTag("nav_item_orders")
                    )

                    // 4. Profile Tab
                    NavigationBarItem(
                        selected = currentScreen == "profile",
                        onClick = { viewModel.navigateTo("profile") },
                        icon = {
                            Icon(
                                imageVector = if (currentScreen == "profile") Icons.Default.Person else Icons.Outlined.Person,
                                contentDescription = "Profile"
                            )
                        },
                        label = { Text("Profile") },
                        modifier = Modifier.testTag("nav_item_profile")
                    )
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (currentUser != null && currentScreen != "product_details") innerPadding else PaddingValues(0.dp))
        ) {
            // Screen router transitions
            Crossfade(
                targetState = currentScreen,
                label = "ScreenCrossfade"
            ) { route ->
                when (route) {
                    // AUTHENTICATION FLOWS (Logged Out)
                    "login" -> LoginScreen(
                        viewModel = viewModel,
                        onRegisterClick = { viewModel.navigateTo("register") },
                        onForgotPasswordClick = { viewModel.navigateTo("forgot_password") }
                    )
                    "register" -> RegisterScreen(
                        viewModel = viewModel,
                        onLoginClick = { viewModel.navigateTo("login") }
                    )
                    "forgot_password" -> ForgotPasswordScreen(
                        viewModel = viewModel,
                        onBackToLogin = { viewModel.navigateTo("login") }
                    )

                    // IN-APP FLOWS (Logged In)
                    "home" -> HomeScreen(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                    "cart" -> CartScreen(
                        viewModel = viewModel,
                        onNavigateToHome = { viewModel.navigateTo("home") },
                        onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                    )
                    "orders" -> OrdersScreen(
                        viewModel = viewModel,
                        onNavigateToHome = { viewModel.navigateTo("home") }
                    )
                    "profile" -> ProfileScreen(
                        viewModel = viewModel,
                        onShowSnackbar = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                    )
                    "product_details" -> ProductDetailsScreen(
                        viewModel = viewModel,
                        onBackClick = { viewModel.navigateTo(lastBottomTab) }
                    )

                    else -> HomeScreen(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(text = "Hello $name!", modifier = modifier)
}
