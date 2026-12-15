package com.example.payreminder.data.model

data class LoginRequest(
    val pin: String,
)

data class OkResponse(
    val ok: Boolean = false,
)

data class OrderRequest(
    val buyer: String,
    val item: String,
    val depositAmount: String,
    val depositDate: String,
)

data class ReminderRequest(
    val title: String,
    val amount: String,
    val due: String,
    val remindDays: Int,
    val note: String,
)

data class Reminder(
    val id: String = "",
    val title: String = "",
    val amount: String = "",
    val due: String = "",
    val remindDays: Int = 0,
    val note: String = "",
    val seq: Int = 0,
    val updatedAt: String = "",
)

data class Order(
    val id: String = "",
    val token: String = "",
    val buyer: String = "",
    val item: String = "",
    val depositAmount: String = "",
    val depositDate: String = "",
    val createdAt: String = "",
    val reminders: List<Reminder> = emptyList(),
)

data class OrderListResponse(
    val orders: List<Order> = emptyList(),
)

data class SingleOrderResponse(
    val order: Order,
)

data class ReminderMutationResponse(
    val ok: Boolean = false,
    val reminder: Reminder? = null,
)

data class ApiError(
    val error: String? = null,
)
