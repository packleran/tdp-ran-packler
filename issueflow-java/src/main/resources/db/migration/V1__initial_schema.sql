CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(255) NOT NULL,
    created_at TIMESTAMP(6)
);

CREATE UNIQUE INDEX ux_users_username_ci
    ON users (lower(username));

CREATE UNIQUE INDEX ux_users_email_ci
    ON users (lower(email));

CREATE TABLE projects (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT NOT NULL REFERENCES users (id),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    deleted BOOLEAN NOT NULL DEFAULT false,
    deleted_at TIMESTAMP(6)
);

CREATE TABLE tickets (
    id BIGSERIAL PRIMARY KEY,
    project_id BIGINT NOT NULL REFERENCES projects (id),
    assignee_id BIGINT REFERENCES users (id),
    title VARCHAR(255) NOT NULL,
    description TEXT,
    status VARCHAR(255) NOT NULL,
    priority VARCHAR(255) NOT NULL,
    type VARCHAR(255) NOT NULL,
    due_date TIMESTAMP(6),
    is_overdue BOOLEAN NOT NULL DEFAULT false,
    deleted BOOLEAN NOT NULL DEFAULT false,
    deleted_at TIMESTAMP(6),
    manual_priority_set BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMP(6),
    updated_at TIMESTAMP(6)
);

CREATE INDEX idx_tickets_project_visible
    ON tickets (project_id, deleted);

CREATE INDEX idx_tickets_assignee_project_status
    ON tickets (assignee_id, project_id, status)
    WHERE deleted = false;

CREATE INDEX idx_tickets_escalation
    ON tickets (due_date)
    WHERE status != 'DONE'
      AND deleted = false
      AND due_date IS NOT NULL;

CREATE TABLE comments (
    id BIGSERIAL PRIMARY KEY,
    ticket_id BIGINT NOT NULL REFERENCES tickets (id),
    author_id BIGINT NOT NULL REFERENCES users (id),
    content TEXT NOT NULL,
    created_at TIMESTAMP(6),
    updated_at TIMESTAMP(6)
);

CREATE INDEX idx_comments_ticket_created
    ON comments (ticket_id, created_at);

CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    action VARCHAR(255) NOT NULL,
    entity_type VARCHAR(255) NOT NULL,
    entity_id BIGINT,
    performed_by BIGINT,
    actor VARCHAR(255) NOT NULL,
    timestamp TIMESTAMP(6) NOT NULL,
    details TEXT
);

CREATE INDEX idx_audit_logs_filters
    ON audit_logs (entity_type, entity_id, action, actor, timestamp DESC);

CREATE TABLE ticket_dependencies (
    id BIGSERIAL PRIMARY KEY,
    ticket_id BIGINT NOT NULL REFERENCES tickets (id),
    blocker_id BIGINT NOT NULL REFERENCES tickets (id),
    CONSTRAINT ux_ticket_dependencies_ticket_blocker UNIQUE (ticket_id, blocker_id)
);

CREATE INDEX idx_ticket_dependencies_blocker
    ON ticket_dependencies (blocker_id);

CREATE TABLE attachments (
    id BIGSERIAL PRIMARY KEY,
    ticket_id BIGINT NOT NULL REFERENCES tickets (id),
    filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(255) NOT NULL,
    file_data bytea NOT NULL,
    uploaded_at TIMESTAMP(6)
);

CREATE INDEX idx_attachments_ticket
    ON attachments (ticket_id);

CREATE TABLE comment_mentions (
    id BIGSERIAL PRIMARY KEY,
    comment_id BIGINT NOT NULL REFERENCES comments (id),
    mentioned_user_id BIGINT NOT NULL REFERENCES users (id),
    CONSTRAINT ux_comment_mentions_comment_user UNIQUE (comment_id, mentioned_user_id)
);

CREATE INDEX idx_comment_mentions_user_comment
    ON comment_mentions (mentioned_user_id, comment_id);

CREATE TABLE revoked_tokens (
    token VARCHAR(512) PRIMARY KEY,
    revoked_at TIMESTAMP(6) NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL
);
