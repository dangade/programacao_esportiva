package br.com.esportesnatv.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class BroadcastChannel(
    val name: String,
    val type: BroadcastType,
    val url: String? = null
) {
    val isYouTube: Boolean
        get() = type == BroadcastType.YOUTUBE

    val isBrazilianTvOrYouTube: Boolean
        get() = type.isBrazilianTvOrYouTube()
}
