-- Users Table
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Pastes table
CREATE TABLE pastes (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255),
    content TEXT NOT NULL,
    language VARCHAR(50) DEFAULT 'text',
    visibility VARCHAR(20) NOT NULL DEFAULT 'public',
    password_hash VARCHAR(255), -- password-protected pastes
    expires_at TIMESTAMP,
    view_count BIGINT NOT NULL DEFAULT 0,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Comments table
CREATE TABLE comments (
    id BIGSERIAL PRIMARY KEY,
    content TEXT NOT NULL,
    paste_id BIGINT NOT NULL REFERENCES pastes(id) ON DELETE CASCADE,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL, -- NULL if anonymous
    parent_comment_id BIGINT REFERENCES comments(id) ON DELETE CASCADE, -- for threaded comments
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Indexes for performance
CREATE INDEX idx_pastes_user_id ON pastes(user_id);
CREATE INDEX idx_pastes_created_at ON pastes(created_at);
CREATE INDEX idx_pastes_expires_at ON pastes(expires_at) WHERE expires_at IS NOT NULL;
CREATE INDEX idx_pastes_visibility ON pastes(visibility);

CREATE INDEX idx_comments_paste_id ON comments(paste_id);
CREATE INDEX idx_comments_user_id ON comments(user_id);
CREATE INDEX idx_comments_parent_id ON comments(parent_comment_id) WHERE parent_comment_id IS NOT NULL;
CREATE INDEX idx_comments_created_at ON comments(created_at);

-- View for paste
CREATE VIEW paste_summary AS
SELECT
    p.*,
    COALESCE(c.comment_count, 0) as comment_count
FROM pastes p
LEFT JOIN (
    SELECT paste_id, COUNT(*) as comment_count
    FROM comments
    GROUP BY paste_id
) c ON p.id = c.paste_id;