package ai.prewave.treeedge.service

import ai.prewave.treeedge.controller.dto.EdgeResponse
import ai.prewave.treeedge.service.model.TreeNode
import ai.prewave.treeedge.error.CycleDetectedException
import ai.prewave.treeedge.error.EdgeAlreadyExistsException
import ai.prewave.treeedge.error.EdgeNotFoundException
import ai.prewave.treeedge.error.MultipleParentsException
import ai.prewave.treeedge.error.NoParentException
import ai.prewave.treeedge.error.SelfLoopException
import ai.prewave.treeedge.repo.TreeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody
import tools.jackson.databind.ObjectMapper

@Service
class TreeService(
    private val treeRepository: TreeRepository,
    private val objectMapper: ObjectMapper,
    private val transactionTemplate: TransactionTemplate
) {

    @Transactional
    fun addEdge(fromId: Int, toId: Int): EdgeResponse {
        if (fromId == toId) {
            throw SelfLoopException(fromId)
        }

        if (treeRepository.exists(fromId, toId)) {
            throw EdgeAlreadyExistsException(fromId, toId)
        }

        if (treeRepository.hasParent(toId)) {
            throw MultipleParentsException(toId)
        }

        if (!treeRepository.hasParent(fromId)) {
            throw NoParentException(fromId)
        }

        if (treeRepository.wouldCreateCycle(fromId, toId)) {
            throw CycleDetectedException(fromId, toId)
        }

        treeRepository.insert(fromId, toId)
        return EdgeResponse(fromId, toId)
    }

    @Transactional
    fun deleteEdge(fromId: Int, toId: Int) {
        if (!treeRepository.exists(fromId, toId)) {
            throw EdgeNotFoundException(fromId, toId)
        }

        treeRepository.deleteSubtree(toId)

        treeRepository.delete(fromId, toId)
    }

    fun buildStreamingResponse(nodeId: Int): StreamingResponseBody {
        if (!treeRepository.nodeExists(nodeId)) {
            throw EdgeNotFoundException(nodeId, nodeId)
        }

        return StreamingResponseBody { outputStream ->
            val writer = outputStream.bufferedWriter(Charsets.UTF_8)

            transactionTemplate.execute {
                writer.write("[")

                val rootNode = TreeNode(id = nodeId, parentId = null)
                writer.write(objectMapper.writeValueAsString(rootNode))
                writer.flush()

                treeRepository.streamSubtree(nodeId).use { stream ->
                    stream.forEach { record ->
                        val from = record.getValue("from_id", Int::class.java)
                        val to = record.getValue("to_id", Int::class.java)
                        val node = TreeNode(id = to, parentId = from)

                        writer.write(",")
                        writer.write(objectMapper.writeValueAsString(node))
                        writer.flush()
                    }
                }

                writer.write("]")
                writer.flush()
            }
        }
    }
}
