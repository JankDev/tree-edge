package ai.prewave.treeedge.repo

import org.jooq.DSLContext
import org.jooq.impl.DSL
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.jooq.test.autoconfigure.JooqTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles

@JooqTest
@ActiveProfiles("test")
@Import(TreeRepository::class)
class TreeRepositoryTest @Autowired constructor(
    private val dsl: DSLContext,
    private val repository: TreeRepository
) {

    @BeforeEach
    fun setup() {
        dsl.deleteFrom(DSL.table(org.jooq.impl.DSL.name("edge"))).execute()
    }

    @Test
    fun `should insert and check existence`() {
        repository.insert(1, 2)
        assertTrue(repository.exists(1, 2))
        assertFalse(repository.exists(2, 1))
    }

    @Test
    fun `should detect cycles in the tree`() {
        repository.insert(1, 2)
        repository.insert(2, 3)

        assertTrue(repository.wouldCreateCycle(3, 1), "Should detect 3 -> 1 creates a cycle")
        assertFalse(repository.wouldCreateCycle(1, 4), "Should not detect cycle for new node")
    }

    @Test
    fun `should delete entire subtree`() {
        repository.insert(1, 2)
        repository.insert(2, 3)
        repository.insert(2, 4)
        repository.insert(5, 6)

        repository.deleteSubtree(2)

        assertFalse(repository.exists(2, 3))
        assertFalse(repository.exists(2, 4))
        assertTrue(repository.exists(1, 2), "Parent link should remain")
        assertTrue(repository.exists(5, 6), "Unrelated branch should remain")
    }

    @Test
    fun `should stream subtree records`() {
        repository.insert(10, 11)
        repository.insert(11, 12)
        
        val results = repository.streamSubtree(10).toList()
        
        assertEquals(2, results.size)
        assertTrue(results.any { it.get("from_id") == 10 && it.get("to_id") == 11 })
    }

    @Test
    fun `should check if node has a parent`() {
        repository.insert(1, 2)
        assertTrue(repository.hasParent(2))
        assertFalse(repository.hasParent(1))
    }
}