package ai.prewave.treeedge

import ai.prewave.treeedge.controller.dto.CreateEdgeRequest
import com.fasterxml.jackson.databind.ObjectMapper
import org.jooq.DSLContext
import org.jooq.impl.DSL
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TreeIntegrationTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @Autowired
    lateinit var dsl: DSLContext

    @BeforeEach
    fun setup() {
        dsl.deleteFrom(DSL.table(DSL.name("edge"))).execute()

        dsl.insertInto(DSL.table(DSL.name("edge")))
            .columns(DSL.field(DSL.name("from_id")), DSL.field(DSL.name("to_id")))
            .values(0, 1)
            .execute()
    }

    @Test
    fun `Flow - Create an edge and verify it exists`() {
        val request = CreateEdgeRequest(fromId = 1, toId = 2)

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
    fun `Flow - Prevent cycles across multiple levels`() {
        mockMvc.perform(
            post("/api/edges").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CreateEdgeRequest(1, 2)))
        )

        mockMvc.perform(
            post("/api/edges").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CreateEdgeRequest(2, 3)))
        )

        mockMvc.perform(
            post("/api/edges").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CreateEdgeRequest(3, 2)))
        )
            .andExpect(status().isUnprocessableContent)
    }

    @Test
    fun `Flow - Delete an edge and verify subtree is gone`() {
        mockMvc.perform(
            post("/api/edges").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CreateEdgeRequest(1, 2)))
        )
        mockMvc.perform(
            post("/api/edges").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CreateEdgeRequest(2, 3)))
        )
        mockMvc.perform(
            post("/api/edges").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CreateEdgeRequest(2, 4)))
        )

        mockMvc.perform(delete("/api/edges/1/2"))
            .andExpect(status().isNoContent)

        mockMvc.perform(get("/api/edges/3/tree"))
            .andExpect(status().isNotFound)
    }

    @Test
    fun `Flow - Stream a large tree structure`() {
        mockMvc.perform(
            post("/api/edges").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CreateEdgeRequest(1, 2)))
        )
        mockMvc.perform(
            post("/api/edges").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CreateEdgeRequest(1, 3)))
        )

        val mvcResult = mockMvc.perform(get("/api/edges/1/tree"))
            .andExpect(request().asyncStarted())
            .andReturn()

        mockMvc.perform(asyncDispatch(mvcResult))
            .andExpect(status().isOk)
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$[0].id").value(1))
            .andExpect(jsonPath("$.length()").value(3))
    }
}