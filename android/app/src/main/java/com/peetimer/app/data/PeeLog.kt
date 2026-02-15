package com.peetimer.app.data

import com.google.gson.annotations.SerializedName

data class PeeLog(
    @SerializedName("id") val id: String? = null,
    @SerializedName("group_id") val groupId: String,
    @SerializedName("recorded_at") val recordedAt: String,
    @SerializedName("created_at") val createdAt: String? = null
)
