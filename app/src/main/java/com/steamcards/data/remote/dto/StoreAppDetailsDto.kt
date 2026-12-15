package com.steamcards.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StoreAppDetailsDto(
    val success: Boolean,
    val data: StoreAppDataDto? = null,
)

@Serializable
data class StoreAppDataDto(
    @SerialName("short_description") val shortDescription: String? = null,
    @SerialName("header_image") val headerImage: String? = null,
)
