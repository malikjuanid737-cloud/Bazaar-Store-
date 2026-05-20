package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.*
import com.example.data.repository.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class ProductReview(
    val id: String,
    val productId: Int,
    val userName: String,
    val rating: Int,
    val comment: String,
    val date: String
)

class ShopViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = AuthRepository(application)
    private val productRepository = ProductRepository()
    private val cartRepository = CartRepository()
    private val orderRepository = OrderRepository()

    // ----------------------------------------------------------------
    // 1. Authentication State
    // ----------------------------------------------------------------
    val currentUser: StateFlow<UserProfile?> = authRepository.currentUser
    
    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    // ----------------------------------------------------------------
    // 2. Product Catalog State
    // ----------------------------------------------------------------
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _productsLoading = MutableStateFlow(false)
    val productsLoading: StateFlow<Boolean> = _productsLoading.asStateFlow()

    private val _productsError = MutableStateFlow<String?>(null)
    val productsError: StateFlow<String?> = _productsError.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    // Advanced: Wishlist & Reviews State
    private val _wishlist = MutableStateFlow<Set<Int>>(emptySet())
    val wishlist: StateFlow<Set<Int>> = _wishlist.asStateFlow()

    private val _reviews = MutableStateFlow<Map<Int, List<ProductReview>>>(emptyMap())
    val reviews: StateFlow<Map<Int, List<ProductReview>>> = _reviews.asStateFlow()

    // ----------------------------------------------------------------
    // 3. Cart State
    // ----------------------------------------------------------------
    val cartItems: StateFlow<List<CartItem>> = cartRepository.cartItems

    val cartTotal: StateFlow<Double> = cartItems.map { items ->
        items.fold(0.0) { sum, item -> sum + ((item.product?.price ?: 0.0) * item.quantity) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // ----------------------------------------------------------------
    // 4. Orders History State
    // ----------------------------------------------------------------
    val orders: StateFlow<List<Order>> = orderRepository.orders

    private val _ordersLoading = MutableStateFlow(false)
    val ordersLoading: StateFlow<Boolean> = _ordersLoading.asStateFlow()

    // ----------------------------------------------------------------
    // 5. Shared Navigation Helper Route
    // ----------------------------------------------------------------
    private val _currentScreen = MutableStateFlow("login")
    val currentScreen: StateFlow<String> = _currentScreen.asStateFlow()

    private val _selectedProductId = MutableStateFlow<Int?>(null)
    val selectedProductId: StateFlow<Int?> = _selectedProductId.asStateFlow()

    init {
        // Load initial catalog
        fetchProducts()
        
        // Seed some sample reviews
        seedInitialReviews()

        // Sync with logged in user's state
        viewModelScope.launch {
            combine(currentUser, products) { user, availableProducts ->
                Pair(user, availableProducts)
            }.collect { (user, availableProducts) ->
                if (user != null) {
                    _currentScreen.value = "home"
                    orderRepository.loadOrders(user.id)
                    cartRepository.loadCart(user.id, availableProducts)
                } else {
                    _currentScreen.value = "login"
                }
            }
        }
    }

    // ----------------------------------------------------------------
    // Operations & Actions
    // ----------------------------------------------------------------

    fun navigateTo(screen: String) {
        _currentScreen.value = screen
    }

    fun selectProductAndNavigate(productId: Int) {
        _selectedProductId.value = productId
        _currentScreen.value = "product_details"
    }

    // AUTH ACTIONS
    fun signIn(email: String, pword: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            val result = authRepository.signIn(email, pword)
            _isAuthLoading.value = false
            if (result.isSuccess) {
                onSuccess()
            } else {
                _authError.value = result.exceptionOrNull()?.message ?: "Sign In failed"
            }
        }
    }

    fun signUp(name: String, email: String, pword: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            _authError.value = null
            val result = authRepository.signUp(name, email, pword)
            _isAuthLoading.value = false
            if (result.isSuccess) {
                onSuccess()
            } else {
                _authError.value = result.exceptionOrNull()?.message ?: "Sign Up failed"
            }
        }
    }

    fun recoverPassword(email: String, onFinished: (String) -> Unit) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            val result = authRepository.recoverPassword(email)
            _isAuthLoading.value = false
            onFinished(result.getOrDefault("Simulated password reset instructions sent."))
        }
    }

    fun updateProfile(name: String, phone: String, address: String, onFinished: (String) -> Unit) {
        val result = authRepository.updateProfile(name, phone, address)
        if (result.isSuccess) {
            onFinished("Profile updated successfully")
        } else {
            onFinished(result.exceptionOrNull()?.message ?: "Failed to update profile")
        }
    }

    fun logout() {
        val user = currentUser.value
        authRepository.logout()
        viewModelScope.launch {
            cartRepository.clearCart(user?.id)
        }
    }

    // CATALOG ACTIONS
    fun fetchProducts() {
        viewModelScope.launch {
            _productsLoading.value = true
            _productsError.value = null
            val result = productRepository.getProducts()
            _productsLoading.value = false
            if (result.isSuccess) {
                _products.value = result.getOrNull() ?: emptyList()
            } else {
                _productsError.value = result.exceptionOrNull()?.message ?: "Failed to load products"
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    // WISHLIST & REVIEWS
    fun toggleWishlist(productId: Int) {
        val current = _wishlist.value.toMutableSet()
        if (current.contains(productId)) {
            current.remove(productId)
        } else {
            current.add(productId)
        }
        _wishlist.value = current
    }

    fun addReview(productId: Int, rating: Int, comment: String) {
        val user = currentUser.value?.name ?: "Guest"
        val reviewId = UUID.randomUUID().toString()
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val newReview = ProductReview(reviewId, productId, user, rating, comment, dateStr)

        val currentMap = _reviews.value.toMutableMap()
        val currentReviews = (currentMap[productId] ?: emptyList()).toMutableList()
        currentReviews.add(0, newReview)
        currentMap[productId] = currentReviews
        _reviews.value = currentMap
    }

    // CART ACTIONS
    fun addToCart(product: Product) {
        val user = currentUser.value
        val userId = user?.id ?: "guest-user-id"
        viewModelScope.launch {
            cartRepository.addToCart(userId, product)
        }
    }

    fun updateCartQuantity(cartItemId: String, quantity: Int) {
        viewModelScope.launch {
            cartRepository.updateQuantity(cartItemId, quantity)
        }
    }

    fun removeFromCart(cartItemId: String) {
        viewModelScope.launch {
            cartRepository.removeFromCart(cartItemId)
        }
    }

    // ORDER ACTIONS
    fun placeOrder(onSuccess: (String) -> Unit) {
        val user = currentUser.value
        val items = cartItems.value
        val total = cartTotal.value

        if (user == null) {
            _authError.value = "Sign in to place an order."
            return
        }

        if (items.isEmpty()) {
            return
        }

        viewModelScope.launch {
            _ordersLoading.value = true
            val result = orderRepository.placeOrder(user.id, items, total)
            _ordersLoading.value = false
            if (result.isSuccess) {
                cartRepository.clearCart(user.id)
                onSuccess("Order placed successfully! Check Order History.")
                _currentScreen.value = "orders"
            } else {
                onSuccess("Failed to place order: ${result.exceptionOrNull()?.message}")
            }
        }
    }

    private fun seedInitialReviews() {
        val seed = mapOf(
            11 to listOf(
                ProductReview("r1", 11, "Sophia Vance", 5, "Remarkable hardware. Compilation takes seconds. Literally the best developer machine.", "2026-05-18"),
                ProductReview("r2", 11, "Marcus Aurelius", 4, "Extremely expensive, but worth every single penny. Display is unbelievably gorgeous.", "2026-05-12")
            ),
            12 to listOf(
                ProductReview("r3", 12, "Jane Oliver", 5, "Amazing sound cancellation. Helps me stay hyper focused in co-working spaces.", "2026-05-15")
            ),
            13 to listOf(
                ProductReview("r4", 13, "Devon Lane", 4, "Perfect leather craft. The laptop compartment is well padded.", "2026-05-17")
            )
        )
        _reviews.value = seed
    }
}
