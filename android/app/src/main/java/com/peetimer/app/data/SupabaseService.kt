package com.peetimer.app.data

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseService {
    @GET("rest/v1/pee_logs")
    suspend fun getLogs(
        @Query("group_id") groupId: String = "eq.${SupabaseConfig.DEFAULT_GROUP_ID}",
        @Query("select") select: String = "*",
        @Query("order") order: String = "recorded_at.desc",
        @Query("limit") limit: Int = 50
    ): List<PeeLog>

    @POST("rest/v1/pee_logs")
    suspend fun addLog(@Body log: PeeLog)
}
