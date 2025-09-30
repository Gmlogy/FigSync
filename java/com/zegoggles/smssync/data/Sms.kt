package com.zegoggles.smssync.data // This line must be correct

import com.google.gson.annotations.SerializedName

data class Sms(
    @SerializedName("address") val address: String,
    @SerializedName("body") val body: String,
    @SerializedName("date") val date: Long,
    @SerializedName("type") val type: Int
)