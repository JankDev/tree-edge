# Prewave Tree Service

A Spring Boot + Kotlin service for managing a supply chain tree structure.

## Running Locally
Requirements:
- Java 17+
- podman (or Docker)
- gradle
- a http client

```bash
# Start PostgreSQL
podman compose up -d

# Run the service
./gradlew bootRun
```

## API Reference

### POST /api/edges
Add a new edge to the tree. Enforces tree integrity.

```bash
curl -X POST http://localhost:8080/api/edges \
  -H "Content-Type: application/json" \
  -d '{"fromId": 1, "toId": 2}'
```

Responses:
- `201 Created` — edge added
- `409 Conflict` — edge already exists
- `422 Unprocessable Entity` — would create cycle, give node two parents, or self-loop

### DELETE /api/edges/{fromId}/{toId}
Delete an edge and cascade-delete its entire subtree.

```bash
curl -X DELETE http://localhost:8080/api/edges/1/2
```

Responses:
- `204 No Content` — deleted successfully
- `404 Not Found` — edge does not exist

### GET /api/tree/{nodeId}
Stream the subtree rooted at the given node as a JSON array.

```bash
curl http://localhost:8080/api/tree/1
```

Response (streamed, chunked transfer encoding):
```json
[
  {"id": 1, "parentId": null},
  {"id": 2, "parentId": 1},
  {"id": 3, "parentId": 1},
  {"id": 4, "parentId": 2},
  {"id": 5, "parentId": 2},
  {"id": 6, "parentId": 3}
]
```

Responses:
- `200 OK` — streaming JSON array
- `404 Not Found` — node does not exist

## Design Decisions

### Tree Integrity
The service enforces strict tree constraints:
- A node can have at most one parent
- No cycles are permitted
- No self-loops

All checks are performed within a single transaction to prevent race conditions.

### Delete Behaviour: Cascade
When an edge is deleted, the entire subtree rooted at the child node is deleted.

**Reasoning**: in a supply chain model, a subtree detached from the root has no meaningful context — it is no longer reachable and would become silent dead data. Cascade deletion keeps the database clean and the semantics explicit.

Alternative approaches considered:
- **Orphan**: leaves detached nodes in the DB. Simpler but produces unreachable data.
- **Reject if has children**: safer but makes deleting any non-leaf node require recursive manual cleanup.

### Streaming Response
For 100k+ node trees, loading the full result into memory would cause `OutOfMemoryError`.

The `GET /api/edges/{nodeId}/tree` endpoint uses:
1. **Recursive CTE** in PostgreSQL — fetches only the requested subtree in one query
2. **JDBC server-side cursor** with `fetchSize(64)` — pages through results in batches
3. **StreamingResponseBody** — writes JSON fragments directly to the HTTP socket as rows arrive
4. **TransactionTemplate** — keeps the database connection open for the duration of the stream (required for cursor-based streaming)

Memory footprint at any point: O(batch_size), not O(tree_size).

### Response Format: Flat Array
Nested JSON (`children: [...]`) is incompatible with streaming — you cannot close a parent's
`}` until all children have been written. A flat array with `parentId` references allows
streaming while giving the client everything needed to reconstruct the tree in O(n).

Nodes are guaranteed to arrive parent-before-child (recursive CTE traverses top-down).

### JOOQ Without Code Generation
Plain DSL is used instead of generated classes to avoid requiring a live database at build time.
The tradeoff is slightly less type-safety on column references, mitigated by keeping all SQL
in the repository layer.
