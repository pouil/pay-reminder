package com.example.payreminder.data.network

import com.squareup.moshi.Moshi
import java.util.concurrent.ConcurrentHashMap
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class ApiFactory(
    private val client: OkHttpClient,
    private val moshi: Moshi,
) {
    private val apis = ConcurrentHashMap<String, PayReminderApi>()

    fun create(serverUrl: String): PayReminderApi {
        val baseUrl = serverUrl.trimEnd('/') + "/"
        return apis.getOrPut(baseUrl) {
            Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(PayReminderApi::class.java)
        }
    }
}
