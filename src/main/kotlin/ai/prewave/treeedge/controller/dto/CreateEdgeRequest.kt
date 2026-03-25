package ai.prewave.treeedge.controller.dto

import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive

data class CreateEdgeRequest(
    @field:NotNull(message = "from_id is required")
    @field:Positive(message = "from_id must be a positive integer")
    val fromId: Int,

    @field:NotNull(message = "to_id is required")
    @field:Positive(message = "to_id must be a positive integer")
    val toId: Int
)
