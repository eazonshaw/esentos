CREATE TABLE IF NOT EXISTS llm_calls (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  session_id VARCHAR(128) NOT NULL,
  provider VARCHAR(128) NOT NULL,
  model VARCHAR(128) NOT NULL,
  input_tokens INTEGER NOT NULL DEFAULT 0,
  output_tokens INTEGER NOT NULL DEFAULT 0,
  total_tokens INTEGER NOT NULL DEFAULT 0,
  latency_millis INTEGER NOT NULL DEFAULT 0,
  success BOOLEAN NOT NULL,
  error_message VARCHAR(1024),
  created_at VARCHAR(64) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_llm_calls_session_id ON llm_calls (session_id);

CREATE TABLE IF NOT EXISTS tool_invocations (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  session_id VARCHAR(128) NOT NULL,
  tool_name VARCHAR(128) NOT NULL,
  arguments_json TEXT,
  result TEXT,
  latency_millis INTEGER NOT NULL DEFAULT 0,
  success BOOLEAN NOT NULL,
  error_message VARCHAR(1024),
  created_at VARCHAR(64) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_tool_invocations_session_id ON tool_invocations (session_id);

CREATE TABLE IF NOT EXISTS sessions (
  session_id VARCHAR(128) PRIMARY KEY,
  profile_name VARCHAR(128) NOT NULL,
  channel VARCHAR(128) NOT NULL,
  user_id VARCHAR(256) NOT NULL,
  messages_json TEXT NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'active',
  created_at VARCHAR(64) NOT NULL,
  last_active_at VARCHAR(64) NOT NULL,
  archived_at VARCHAR(64),
  UNIQUE (channel, user_id, profile_name)
);

CREATE INDEX IF NOT EXISTS idx_sessions_user_profile ON sessions (user_id, profile_name);
