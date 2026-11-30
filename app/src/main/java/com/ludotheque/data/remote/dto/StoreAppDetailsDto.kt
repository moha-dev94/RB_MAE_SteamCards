package com.ludotheque.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Réponse du Store Steam pour un jeu : `{"730": {"success": true, "data": {...}}}`.
 * Si `success` vaut false (jeu retiré, région bloquée…), `data` est absent.
 */
@Serializable
data class StoreAppDetailsDto(
    val success: Boolean,
    val data: StoreAppDataDto? = null,
)

/** Le contenu de `data` : seulement les deux champs qui habillent la carte. */
@Serializable
data class StoreAppDataDto(
    // @SerialName : le JSON utilise snake_case, Kotlin utilise camelCase.
    @SerialName("short_description") val shortDescription: String? = null,
    @SerialName("header_image") val headerImage: String? = null,
)
