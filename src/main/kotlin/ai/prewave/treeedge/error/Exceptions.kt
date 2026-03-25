package ai.prewave.treeedge.error

class EdgeNotFoundException(fromId: Int, toId: Int) :
    RuntimeException("Edge $fromId → $toId does not exist")

class EdgeAlreadyExistsException(fromId: Int, toId: Int) :
    RuntimeException("Edge $fromId → $toId already exists")

class MultipleParentsException(toId: Int) :
    RuntimeException("Node $toId already has a parent. A tree node can only have one parent.")

class NoParentException(fromId: Int) :
    RuntimeException("Node $fromId has no parent")

class CycleDetectedException(fromId: Int, toId: Int) :
    RuntimeException("Adding edge $fromId → $toId would create a cycle in the tree.")

class SelfLoopException(nodeId: Int) :
    RuntimeException("A node cannot have an edge to itself (node $nodeId).")
