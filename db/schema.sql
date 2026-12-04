-- Esquema de la base de datos de métricas (H2). Se ejecuta automáticamente al iniciar la aplicación.
-- Cada fila es una ejecución de un componente: qué se usó, por qué y cómo le fue.

CREATE TABLE IF NOT EXISTS executions (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    strategy_id     VARCHAR(64)  NOT NULL,
    processing_mode VARCHAR(16)  NOT NULL,
    text_length     INT          NOT NULL CHECK (text_length >= 0),
    elapsed_ms      DOUBLE       NOT NULL CHECK (elapsed_ms >= 0),
    ok              BOOLEAN      NOT NULL,
    reason          VARCHAR(500),
    error           VARCHAR(500),
    created_at      TIMESTAMP    NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_executions_strategy ON executions (strategy_id);
CREATE INDEX IF NOT EXISTS idx_executions_created  ON executions (created_at);
