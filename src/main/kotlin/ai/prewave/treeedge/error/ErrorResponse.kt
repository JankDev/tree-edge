package ai.prewave.treeedge.error

data class ErrorResponse(
    val status: Int,
    val error: String,
    val message: String
)