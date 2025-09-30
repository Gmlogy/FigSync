package com.zegoggles.smssync.data

import com.google.gson.annotations.SerializedName

/**
 * Represents a single contact record to be sent to the backend API.
 * The field names are mapped to the Lambda's expected input using @SerializedName.
 */
data class Contact(
    @SerializedName("contact_id") val contactId: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("phone_number") val phoneNumber: String?,
    @SerializedName("email") val email: String?,
    // You can add more fields here if your backend supports them
    // @SerializedName("company") val company: String?,
    // @SerializedName("job_title") val jobTitle: String?
)