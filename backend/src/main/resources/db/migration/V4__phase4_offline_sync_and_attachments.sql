CREATE TABLE sync_operations (
    operation_id UUID PRIMARY KEY,
    workshop_id UUID NOT NULL REFERENCES workshops(id),
    user_id UUID REFERENCES users(id),
    entity_type VARCHAR(60) NOT NULL,
    entity_id UUID NOT NULL,
    action VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'APPLIED',
    client_timestamp TIMESTAMP WITH TIME ZONE NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_sync_operations_workshop ON sync_operations(workshop_id, processed_at);

CREATE TABLE attachments (
    id UUID PRIMARY KEY,
    workshop_id UUID NOT NULL REFERENCES workshops(id),
    entity_type VARCHAR(60) NOT NULL,
    entity_id UUID NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    size_bytes BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_attachments_entity ON attachments(workshop_id, entity_type, entity_id);
