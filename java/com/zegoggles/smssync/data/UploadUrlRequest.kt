package com.zegoggles.smssync.data

import com.google.gson.annotations.SerializedName

data class UploadUrlRequest(
    @SerializedName("filename") val filename: String,
    @SerializedName("contentType") val contentType: String
)