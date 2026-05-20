package com.example.data.api

import com.example.data.model.*
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface SupabaseAuthService {
    @POST("auth/v1/signup")
    suspend fun signUp(
        @Header("apikey") apiKey: String,
        @Body body: Map<String, String>
    ): Response<AuthTokenResponse>

    @POST("auth/v1/token")
    suspend fun signIn(
        @Header("apikey") apiKey: String,
        @Query("grant_type") grantType: String = "password",
        @Body body: Map<String, String>
    ): Response<AuthTokenResponse>

    @POST("auth/v1/recover")
    suspend fun recoverPassword(
        @Header("apikey") apiKey: String,
        @Body body: Map<String, String>
    ): Response<Unit>
}

interface SupabaseDatabaseService {
    @GET("rest/v1/products")
    suspend fun getProducts(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("select") select: String = "*"
    ): Response<List<Product>>

    @GET("rest/v1/cart_items")
    suspend fun getCartItems(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("user_id") userIdQuery: String, // e.g. "eq.uuid"
        @Query("select") select: String = "*"
    ): Response<List<CartItem>>

    @POST("rest/v1/cart_items")
    suspend fun insertCartItem(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body cartItem: CartItem
    ): Response<List<CartItem>>

    @DELETE("rest/v1/cart_items")
    suspend fun deleteCartItem(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idQuery: String // e.g. "eq.id"
    ): Response<Unit>

    @DELETE("rest/v1/cart_items")
    suspend fun deleteCartItemsByUser(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("user_id") userIdQuery: String // e.g. "eq.uuid"
    ): Response<Unit>

    @PATCH("rest/v1/cart_items")
    suspend fun updateCartItem(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("id") idQuery: String, // e.g. "eq.id"
        @Header("Prefer") prefer: String = "return=representation",
        @Body updates: Map<String, Int> // e.g. {"quantity": 2}
    ): Response<List<CartItem>>

    @POST("rest/v1/orders")
    suspend fun insertOrder(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body order: Order
    ): Response<List<Order>>

    @POST("rest/v1/order_items")
    suspend fun insertOrderItems(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "return=representation",
        @Body items: List<OrderItem>
    ): Response<List<OrderItem>>

    @GET("rest/v1/orders")
    suspend fun getOrders(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("user_id") userIdQuery: String, // e.g. "eq.uuid"
        @Query("select") select: String = "*"
    ): Response<List<Order>>

    @GET("rest/v1/order_items")
    suspend fun getOrderItems(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("order_id") orderIdQuery: String, // e.g. "eq.orderId"
        @Query("select") select: String = "*"
    ): Response<List<OrderItem>>
}
