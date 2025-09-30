package com.zegoggles.smssync.data

import com.google.gson.annotations.SerializedName

data class PhotoMetadata(
    @SerializedName("photoId") val photoId: String,
    @SerializedName("s3_key") val s3Key: String,
    @SerializedName("file_name") val fileName: String,
    @SerializedName("taken_date") val takenDate: Long,
    @SerializedName("file_size") val fileSize: Long,
    @SerializedName("width") val width: Int,
    @SerializedName("height") val height: Int,
    @SerializedName("mime_type") val mimeType: String
)