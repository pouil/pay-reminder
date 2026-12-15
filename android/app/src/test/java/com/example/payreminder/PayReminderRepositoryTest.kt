package com.example.payreminder

import com.example.payreminder.data.model.OrderRequest
import com.example.payreminder.data.model.ReminderRequest
import com.example.payreminder.data.network.ApiFactory
import com.example.payreminder.data.network.AppException
import com.example.payreminder.data.repository.PayReminderRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PayReminderRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: PayReminderRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
        val client = OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(2, TimeUnit.SECONDS)
            .build()
        repository = PayReminderRepository(
            apiFactory = ApiFactory(client, moshi),
            moshi = moshi,
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun login_extractsAdminCookie() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Set-Cookie", "admin=session-value; HttpOnly; Path=/")
                .setHeader("Content-Type", "application/json")
                .setBody("""{"ok":true}"""),
        )

        val cookie = repository.login(server.url("/").toString(), "secret")

        assertEquals("admin=session-value", cookie)
        assertEquals("/api/login", server.takeRequest().path)
    }

    @Test
    fun login_invalidPinUsesBackendMessage() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"error":"口令不对"}"""),
        )

        val error = runCatching {
            repository.login(server.url("/").toString(), "wrong")
        }.exceptionOrNull()

        assertTrue(error is AppException)
        assertEquals(401, (error as AppException).statusCode)
        assertEquals("口令不对", error.message)
    }

    @Test
    fun getOrders_sendsCookieAndParsesNestedReminder() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "orders": [
                        {
                          "id": "order-1",
                          "token": "buyer-token",
                          "buyer": "王女士",
                          "item": "手工咖啡礼盒",
                          "depositAmount": "150",
                          "depositDate": "2026-12-14",
                          "reminders": [
                            {
                              "id": "rem-1",
                              "title": "尾款",
                              "amount": "350",
                              "due": "2026-12-20",
                              "remindDays": 3,
                              "note": "货到后通知"
                            }
                          ]
                        }
                      ]
                    }
                    """.trimIndent(),
                ),
        )

        val orders = repository.getOrders(server.url("/").toString(), "admin=test")

        assertEquals("王女士", orders.first().buyer)
        assertEquals("尾款", orders.first().reminders.first().title)
        assertEquals("admin=test", server.takeRequest().getHeader("Cookie"))
    }

    @Test
    fun createOrder_sendsUserFieldsAndReturnsOrder() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "order": {
                        "id": "order-1",
                        "token": "buyer-token",
                        "buyer": "李先生",
                        "item": "定制木盒",
                        "depositAmount": "200",
                        "depositDate": "2026-12-15",
                        "reminders": []
                      }
                    }
                    """.trimIndent(),
                ),
        )

        val order = repository.createOrder(
            server.url("/").toString(),
            "admin=test",
            OrderRequest("李先生", "定制木盒", "200", "2026-12-15"),
        )

        assertEquals("定制木盒", order.item)
        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("李先生"))
        assertTrue(body.contains("定制木盒"))
    }

    @Test
    fun updateReminder_returnsUpdatedRecord() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "ok": true,
                      "reminder": {
                        "id": "rem-1",
                        "title": "尾款",
                        "amount": "380",
                        "due": "2026-12-22",
                        "remindDays": 5,
                        "note": "已改期",
                        "seq": 1
                      }
                    }
                    """.trimIndent(),
                ),
        )

        val reminder = repository.updateReminder(
            server.url("/").toString(),
            "admin=test",
            "order-1",
            "rem-1",
            ReminderRequest("尾款", "380", "2026-12-22", 5, "已改期"),
        )

        assertEquals(380, reminder.amount.toInt())
        assertEquals(1, reminder.seq)
        val request = server.takeRequest()
        assertEquals("/api/orders/order-1/reminders/rem-1", request.path)
        assertEquals("PUT", request.method)
    }
}
