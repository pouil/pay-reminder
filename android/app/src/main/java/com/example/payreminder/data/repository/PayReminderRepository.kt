package com.example.payreminder.data.repository

import com.example.payreminder.data.model.ApiError
import com.example.payreminder.data.model.LoginRequest
import com.example.payreminder.data.model.Order
import com.example.payreminder.data.model.OrderRequest
import com.example.payreminder.data.model.Reminder
import com.example.payreminder.data.model.ReminderRequest
import com.example.payreminder.data.network.ApiFactory
import com.example.payreminder.data.network.AppException
import com.squareup.moshi.Moshi
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import retrofit2.Response

class PayReminderRepository(
    private val apiFactory: ApiFactory,
    private val moshi: Moshi,
) {
    private val errorAdapter = moshi.adapter(ApiError::class.java)

    suspend fun login(serverUrl: String, pin: String): String = networkCall {
        val response = apiFactory.create(serverUrl).login(LoginRequest(pin))
        if (!response.isSuccessful) {
            throw AppException(readError(response), response.code())
        }
        val setCookie = response.headers()["Set-Cookie"]
            ?: throw AppException("服务器未返回登录会话")
        val cookie = setCookie.substringBefore(';').trim()
        if (!cookie.startsWith("admin=")) {
            throw AppException("服务器返回的登录会话无效")
        }
        cookie
    }

    suspend fun getOrders(serverUrl: String, cookie: String): List<Order> = networkCall {
        apiFactory.create(serverUrl)
            .getOrders(cookie)
            .bodyOrThrow()
            .orders
    }

    suspend fun createOrder(
        serverUrl: String,
        cookie: String,
        request: OrderRequest,
    ): Order = networkCall {
        apiFactory.create(serverUrl)
            .createOrder(cookie, request)
            .bodyOrThrow()
            .order
    }

    suspend fun deleteOrder(
        serverUrl: String,
        cookie: String,
        orderId: String,
    ) = networkCall {
        apiFactory.create(serverUrl)
            .deleteOrder(cookie, orderId)
            .bodyOrThrow()
    }

    suspend fun addReminder(
        serverUrl: String,
        cookie: String,
        orderId: String,
        request: ReminderRequest,
    ) = networkCall {
        apiFactory.create(serverUrl)
            .addReminder(cookie, orderId, request)
            .bodyOrThrow()
    }

    suspend fun updateReminder(
        serverUrl: String,
        cookie: String,
        orderId: String,
        reminderId: String,
        request: ReminderRequest,
    ): Reminder = networkCall {
        val result = apiFactory.create(serverUrl)
            .updateReminder(cookie, orderId, reminderId, request)
            .bodyOrThrow()
        result.reminder ?: throw AppException("服务器未返回更新后的补款日程")
    }

    suspend fun deleteReminder(
        serverUrl: String,
        cookie: String,
        orderId: String,
        reminderId: String,
    ) = networkCall {
        apiFactory.create(serverUrl)
            .deleteReminder(cookie, orderId, reminderId)
            .bodyOrThrow()
    }

    private fun <T> Response<T>.bodyOrThrow(): T {
        if (!isSuccessful) {
            throw AppException(readError(this), code())
        }
        return body() ?: throw AppException("服务器返回了空数据")
    }

    private fun readError(response: Response<*>): String {
        val raw = response.errorBody()?.string()
        val backendMessage = raw?.let {
            runCatching { errorAdapter.fromJson(it)?.error }.getOrNull()
        }
        if (!backendMessage.isNullOrBlank()) return backendMessage

        return when (response.code()) {
            401 -> "登录已失效，请重新登录"
            404 -> "订单或补款日程不存在"
            429 -> "尝试次数过多，请稍后重试"
            in 500..599 -> "服务器暂时出错，请稍后重试"
            else -> "请求失败（HTTP ${response.code()}）"
        }
    }

    private suspend fun <T> networkCall(block: suspend () -> T): T {
        return try {
            block()
        } catch (error: AppException) {
            throw error
        } catch (_: SocketTimeoutException) {
            throw AppException("服务器响应超时，Render 免费服务可能需要约一分钟唤醒，请重试")
        } catch (_: UnknownHostException) {
            throw AppException("无法解析服务器地址，请检查服务地址和网络")
        } catch (_: IOException) {
            throw AppException("无法连接服务器，请检查服务地址和后端是否正常运行")
        } catch (error: Exception) {
            throw AppException("数据处理失败：${error.message ?: "未知错误"}")
        }
    }
}
