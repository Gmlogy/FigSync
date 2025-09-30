package com.zegoggles.smssync.data

import com.google.gson.annotations.SerializedName

/**
 * A wrapper class to match the JSON structure expected by the /contacts Lambda function.
 */
data class ContactsRequest(
    @SerializedName("contacts") val contacts: List<Contact>
)