CREATE TABLE admin_credentials (
  username TEXT PRIMARY KEY,
  bootstrap_hash TEXT NOT NULL,
  password_hash TEXT NOT NULL
);
