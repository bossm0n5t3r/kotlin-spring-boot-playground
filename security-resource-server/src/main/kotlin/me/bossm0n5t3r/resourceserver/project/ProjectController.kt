package me.bossm0n5t3r.resourceserver.project

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/projects")
class ProjectController(
    private val projectRepository: ProjectRepository,
) {
    @GetMapping fun listProjects(): List<Project> = projectRepository.findAll()

    @GetMapping("/{id}")
    fun getProject(@PathVariable id: String): ResponseEntity<Project> =
        projectRepository.findById(id)?.let { ResponseEntity.ok(it) }
            ?: ResponseEntity.notFound().build()
}
