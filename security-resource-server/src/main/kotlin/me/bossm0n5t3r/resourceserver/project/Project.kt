package me.bossm0n5t3r.resourceserver.project

data class Project(
    val id: String,
    val name: String,
    val ownerId: String,
    val tenantId: String,
)
