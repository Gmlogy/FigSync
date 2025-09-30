package com.zegoggles.smssync.data

import com.google.gson.annotations.SerializedName

data class UploadUrlResponse(
    @SerializedName("uploadUrl") val uploadUrl: String,
    @SerializedName("s3Key") val s3Key: String,
    @SerializedName("photoId") val photoId: String
)