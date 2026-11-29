package me.bossm0n5t3r.resourceserver.web

data class MeResponse(
    val subject: String,
    val clientId: String?,
    val audience: List<String>,
    val authorities: List<String>,
)
