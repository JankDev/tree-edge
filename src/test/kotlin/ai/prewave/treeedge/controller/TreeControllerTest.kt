package ai.prewave.treeedge.controller

import ai.prewave.treeedge.config.ObjectMapperConfig
import ai.prewave.treeedge.controller.dto.CreateEdgeRequest
import ai.prewave.treeedge.controller.dto.EdgeResponse
import ai.prewave.treeedge.error.*
import ai.prewave.treeedge.service.TreeService
import com.fasterxml.jackson.databind.ObjectMapper
import io.mockk.every
import com.ninjasquad.springmockk.MockkBean
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

@WebMvcTest(TreeController::class, GlobalExceptionHandler::class)
@Import(ObjectMapperConfig::class)
class TreeControllerTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @MockkBean
    lateinit var treeService: TreeService

    @Test
    fun `createEdge should return 201 when successful`() {
        val request = CreateEdgeRequest(fromId = 1, toId = 2)
        every { treeService.addEdge(1, 2) } returns EdgeResponse(1, 2)

        mockMvc.perform(
            post("/api/edges")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.fromId").value(1))
            .andExpect(jsonPath("$.toId").value(2))
    }

    @Test
    fun `createEdge should return 422 when cycle detected`() {
        val request = CreateEdgeRequest(fromId = 1, toId = 2)
        every { treeService.addEdge(1, 2) } throws CycleDetectedException(1, 2)

        mockMvc.perform(
            post("/api/edges")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isUnprocessableEntity)
            .andExpect(jsonPath("$.status").value(422))
            .andExpect(jsonPath("$.error").value("Unprocessable Entity"))
    }

    @Test
    fun `deleteEdge should return 204 on success`() {
        every { treeService.deleteEdge(1, 2) } returns Unit

        mockMvc.perform(delete("/api/edges/1/2"))
            .andExpect(status().isNoContent)
    }

    @Test
    fun `deleteEdge should return 404 when edge missing`() {
        every { treeService.deleteEdge(1, 99) } throws EdgeNotFoundException(1, 99)

        mockMvc.perform(delete("/api/edges/1/99"))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").exists())
    }

    @Test
    fun `getTree should return 404 if node does not exist`() {
        every { treeService.buildStreamingResponse(99) } throws EdgeNotFoundException(99, 99)

        mockMvc.perform(get("/api/edges/99/tree"))
            .andExpect(status().isNotFound)
    }
}