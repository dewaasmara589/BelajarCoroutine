package com.test.belajarcoroutine

import retrofit2.Call
import retrofit2.Response
import retrofit2.http.GET

interface MyAPI {
    @GET("comments")
    // handel error tanpa harus awaitResponse di MainActivity
    suspend fun getComments(): Response<List<Comment>>
}
