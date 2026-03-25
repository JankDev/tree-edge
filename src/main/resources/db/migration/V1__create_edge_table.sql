CREATE TABLE edge (
    from_id INTEGER NOT NULL,
    to_id   INTEGER NOT NULL,
    CONSTRAINT pk_edge PRIMARY KEY (from_id, to_id)
);
INSERT INTO edge (from_id, to_id) VALUES (0, 1);

CREATE INDEX idx_edge_to_id ON edge (to_id);

CREATE INDEX idx_edge_from_id ON edge (from_id);
