package com.example.payreminder.data.network

class AppException(
    override val message: String,
    val statusCode: Int? = null,
) : Exception(message)
