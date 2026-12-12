package com.example.duochat.data

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

interface Api {
    @POST("auth/request-otp") suspend fun requestOtp(@Body b: PhoneBody): OtpResponse
    @POST("auth/verify") suspend fun verify(@Body b: VerifyBody): AuthResponse
    @GET("me") suspend fun me(): User
    @PUT("me") suspend fun updateMe(@Body b: ProfileBody): User
    @GET("users") suspend fun users(@Query("q") q: String? = null): List<User>
    @GET("users/{id}") suspend fun user(@Path("id") id: Int): User
    @GET("chats") suspend fun chats(): List<ChatSummary>
    @GET("messages/{id}") suspend fun messages(@Path("id") id: Int): List<Message>
    @POST("messages") suspend fun send(@Body b: SendBody): Message
    @POST("chats/{id}/read") suspend fun markRead(@Path("id") id: Int): OkResponse
    @GET("status") suspend fun statuses(): List<StatusItem>
    @POST("status") suspend fun addStatus(@Body b: StatusBody): StatusItem
    @POST("status/{id}/view") suspend fun viewStatus(@Path("id") id: Int): OkResponse
    @GET("calls") suspend fun calls(): List<CallItem>
    @POST("calls") suspend fun addCall(@Body b: CallBody): CallItem
}

object Net {
    @Volatile var token: String? = null

    val client: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
            token?.let { req.header("Authorization", "Bearer $it") }
            chain.proceed(req.build())
        }
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    val api: Api = Retrofit.Builder()
        .baseUrl(Config.BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(Api::class.java)
}
