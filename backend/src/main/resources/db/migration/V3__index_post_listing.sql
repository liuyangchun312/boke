-- Public and admin article lists filter by status and order by created_at DESC, id DESC.
CREATE INDEX idx_posts_status_created_id ON posts(status, created_at, id);
