package ai.prewave.treeedge.controller

import ai.prewave.treeedge.controller.dto.CreateEdgeRequest
import ai.prewave.treeedge.controller.dto.EdgeResponse
import ai.prewave.treeedge.service.TreeService
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody

@RestController
@RequestMapping("/api/edges")
class TreeController(private val treeService: TreeService) {
    @PostMapping
    fun createEdge(
        @Valid @RequestBody request: CreateEdgeRequest
    ): ResponseEntity<EdgeResponse> {
        log.info("POST /edges fromId={} toId={}", request.fromId, request.toId)
        val edge = treeService.addEdge(request.fromId, request.toId)
        log.debug("Edge created: {} → {}", edge.fromId, edge.toId)
        return ResponseEntity.status(HttpStatus.CREATED).body(edge)
    }

    @DeleteMapping("/{fromId}/{toId}")
    fun deleteEdge(
        @PathVariable fromId: Int,
        @PathVariable toId: Int
    ): ResponseEntity<Void> {
        log.info("DELETE /edges fromId={} toId={}", fromId, toId)
        treeService.deleteEdge(fromId, toId)
        log.debug("Edge deleted: {} → {} (subtree cascaded)", fromId, toId)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/{nodeId}/tree", produces = [MediaType.APPLICATION_JSON_VALUE])
    fun getTree(@PathVariable nodeId: Int): ResponseEntity<StreamingResponseBody> {
        log.info("GET /tree nodeId={}", nodeId)
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(treeService.buildStreamingResponse(nodeId))
    }

    companion object {
        private val log = LoggerFactory.getLogger(TreeController::class.java)
    }
}
