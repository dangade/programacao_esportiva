package br.com.esportesnatv.domain.model

data class SocialAgendaImage(
    val thumbUrl: String,
    val fullsizeUrl: String,
    val alt: String
)

data class SocialAgendaPost(
    val id: String,
    val text: String,
    val createdAtIso: String,
    val postUrl: String,
    val images: List<SocialAgendaImage>
)
