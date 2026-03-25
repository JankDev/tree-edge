package ai.prewave.treeedge.repo

import org.jooq.DSLContext
import org.jooq.Record
import org.jooq.impl.DSL
import org.jooq.impl.SQLDataType
import org.springframework.stereotype.Repository
import java.util.stream.Stream

@Repository
class TreeRepository(private val dsl: DSLContext) {

    fun insert(from: Int, to: Int): Int =
        dsl.insertInto(edge)
            .columns(fromId, toId)
            .values(from, to)
            .execute()

    fun delete(from: Int, to: Int): Int =
        dsl.deleteFrom(edge)
            .where(fromId.eq(from).and(toId.eq(to)))
            .execute()

    fun exists(from: Int, to: Int): Boolean =
        dsl.fetchExists(
            dsl.selectOne()
                .from(edge)
                .where(fromId.eq(from).and(toId.eq(to)))
        )

    fun hasParent(nodeId: Int): Boolean =
        dsl.fetchExists(
            dsl.selectOne()
                .from(edge)
                .where(toId.eq(nodeId))
        )

    fun wouldCreateCycle(from: Int, to: Int): Boolean {
        val sql = """
            WITH RECURSIVE reachable AS (
                SELECT to_id AS node_id
                FROM edge
                WHERE from_id = ?
                UNION ALL
                SELECT e.to_id
                FROM edge e
                INNER JOIN reachable r ON e.from_id = r.node_id
            )
            SELECT EXISTS (SELECT 1 FROM reachable WHERE node_id = ?)
        """.trimIndent()

        return dsl.fetchOne(sql, to, from)
            ?.getValue(0, Boolean::class.java)
            ?: false
    }

    fun deleteSubtree(subtreeRoot: Int): Int {
        val sql = """
            WITH RECURSIVE subtree AS (
                SELECT from_id, to_id
                FROM edge
                WHERE from_id = ?
                UNION ALL
                SELECT e.from_id, e.to_id
                FROM edge e
                INNER JOIN subtree s ON e.from_id = s.to_id
            )
            DELETE FROM edge
            WHERE from_id IN (SELECT DISTINCT from_id FROM subtree)
        """.trimIndent()

        return dsl.execute(sql, subtreeRoot)
    }

    fun streamSubtree(rootId: Int): Stream<Record> {
        val sql = """
            WITH RECURSIVE tree AS (
                SELECT from_id, to_id
                FROM edge
                WHERE from_id = ?
                UNION ALL
                SELECT e.from_id, e.to_id
                FROM edge e
                INNER JOIN tree t ON e.from_id = t.to_id
            )
            SELECT from_id, to_id FROM tree
        """.trimIndent()

        return dsl.resultQuery(sql, rootId)
            .fetchSize(64)
            .fetchStream()
    }

    fun nodeExists(nodeId: Int): Boolean {
        val sql = """
            SELECT EXISTS (
                SELECT 1 FROM edge WHERE from_id = ? OR to_id = ?
            )
        """.trimIndent()

        return dsl.fetchOne(sql, nodeId, nodeId)
            ?.getValue(0, Boolean::class.java)
            ?: false
    }

    companion object {
        private val edge = DSL.table(DSL.name("edge"))
        private val fromId = DSL.field(DSL.name("from_id"), SQLDataType.INTEGER.nullable(false))
        private val toId = DSL.field(DSL.name("to_id"), SQLDataType.INTEGER.nullable(false))

    }
}
