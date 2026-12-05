package br.com.esportesnatv.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class BroadcastType(val label: String) {
    TV_ABERTA("TV Aberta"),
    TV_FECHADA("TV Fechada"),
    YOUTUBE("YouTube BR"),
    STREAMING("Streaming");

    fun isBrazilianTvOrYouTube(): Boolean {
        return this == TV_ABERTA || this == TV_FECHADA || this == YOUTUBE
    }
}
