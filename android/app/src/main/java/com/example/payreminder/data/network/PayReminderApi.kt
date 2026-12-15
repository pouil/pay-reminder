package com.example.payreminder.data.network

import com.example.payreminder.data.model.LoginRequest
import com.example.payreminder.data.model.OkResponse
import com.example.payreminder.data.model.OrderListResponse
import com.example.payreminder.data.model.OrderRequest
import com.example.payreminder.data.model.ReminderMutationResponse
import com.example.payreminder.data.model.ReminderRequest
import com.example.payreminder.data.model.SingleOrderResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface PayReminderApi {
    @POST("api/login")
    suspend fun login(@Body request: LoginRequest): Response<OkResponse>

    @GET("api/orders")
    suspend fun getOrders(
        @Header("Cookie") cookie: String,
    ): Response<OrderListResponse>

    @POST("api/orders")
    suspend fun createOrder(
        @Header("Cookie") cookie: String,
        @Body request: OrderRequest,
    ): Response<SingleOrderResponse>

    @DELETE("api/orders/{id}")
    suspend fun deleteOrder(
        @Header("Cookie") cookie: String,
        @Path("id") id: String,
    ): Response<OkResponse>

    @POST("api/orders/{id}/reminders")
    suspend fun addReminder(
        @Header("Cookie") cookie: String,
        @Path("id") orderId: String,
        @Body request: ReminderRequest,
    ): Response<OkResponse>

    @PUT("api/orders/{orderId}/reminders/{reminderId}")
    suspend fun updateReminder(
        @Header("Cookie") cookie: String,
        @Path("orderId") orderId: String,
        @Path("reminderId") reminderId: String,
        @Body request: ReminderRequest,
    ): Response<ReminderMutationResponse>

    @DELETE("api/orders/{orderId}/reminders/{reminderId}")
    suspend fun deleteReminder(
        @Header("Cookie") cookie: String,
        @Path("orderId") orderId: String,
        @Path("reminderId") reminderId: String,
    ): Response<OkResponse>
}
