package ai.prewave.treeedge.service

import ai.prewave.treeedge.error.*
import ai.prewave.treeedge.repo.TreeRepository
import io.mockk.Ordering
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import tools.jackson.databind.ObjectMapper
import org.springframework.transaction.support.TransactionTemplate

@ExtendWith(MockKExtension::class)
class TreeServiceTest {

    @MockK
    lateinit var treeRepository: TreeRepository

    @MockK
    lateinit var objectMapper: ObjectMapper

    @MockK
    lateinit var transactionTemplate: TransactionTemplate

    @InjectMockKs
    lateinit var treeService: TreeService

    @Test
    fun `addEdge should throw SelfLoopException when fromId equals toId`() {
        assertThrows<SelfLoopException> {
            treeService.addEdge(1, 1)
        }
    }

    @Test
    fun `addEdge should throw MultipleParentsException if toId already has a parent`() {
        every { treeRepository.exists(1, 2) } returns false
        every { treeRepository.hasParent(2) } returns true

        assertThrows<MultipleParentsException> {
            treeService.addEdge(1, 2)
        }
    }

    @Test
    fun `addEdge should throw NoParentException if fromId is not a root or connected`() {
        every { treeRepository.exists(1, 2) } returns false
        every { treeRepository.hasParent(2) } returns false
        every { treeRepository.hasParent(1) } returns false

        assertThrows<NoParentException> {
            treeService.addEdge(1, 2)
        }
    }

    @Test
    fun `addEdge should throw CycleDetectedException if repository detects a loop`() {
        every { treeRepository.exists(1, 2) } returns false
        every { treeRepository.hasParent(2) } returns false
        every { treeRepository.hasParent(1) } returns true
        every { treeRepository.wouldCreateCycle(1, 2) } returns true

        assertThrows<CycleDetectedException> {
            treeService.addEdge(1, 2)
        }
    }

    @Test
    fun `addEdge should successfully insert when all validations pass`() {
        every { treeRepository.exists(1, 2) } returns false
        every { treeRepository.hasParent(2) } returns false
        every { treeRepository.hasParent(1) } returns true
        every { treeRepository.wouldCreateCycle(1, 2) } returns false
        every { treeRepository.insert(1, 2) } returns 1

        val result = treeService.addEdge(1, 2)

        assertEquals(1, result.fromId)
        assertEquals(2, result.toId)
        verify(exactly = 1) { treeRepository.insert(1, 2) }
    }

    @Test
    fun `deleteEdge should throw EdgeNotFoundException if edge does not exist`() {
        every { treeRepository.exists(1, 2) } returns false

        assertThrows<EdgeNotFoundException> {
            treeService.deleteEdge(1, 2)
        }
    }

    @Test
    fun `deleteEdge should delete subtree and then the edge`() {
        every { treeRepository.exists(1, 2) } returns true
        every { treeRepository.deleteSubtree(2) } returns 1
        every { treeRepository.delete(1, 2) } returns 1

        treeService.deleteEdge(1, 2)

        verify(ordering = Ordering.SEQUENCE) {
            treeRepository.exists(1, 2)
            treeRepository.deleteSubtree(2)
            treeRepository.delete(1, 2)
        }
    }
}