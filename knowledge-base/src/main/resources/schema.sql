CREATE TABLE IF NOT EXISTS knowledge_document (
    id            VARCHAR(36)  PRIMARY KEY,
    file_name     VARCHAR(255) NOT NULL,
    file_type     VARCHAR(20),
    file_size     BIGINT,
    file_path     VARCHAR(500),
    status        VARCHAR(20)  NOT NULL DEFAULT 'UPLOADED',
    chunk_count   INT          DEFAULT 0,
    error_message VARCHAR(2000),
    chunk_ids     VARCHAR(5000),
    upload_time   DATETIME,
    update_time   DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
