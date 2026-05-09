-- Run after seeding realistic conversations/messages:
--
-- docker exec -i chat-postgres psql -U chatapp -d chatapp `
--   -v conversation_id="'<conversation-uuid>'" `
--   -v user_id="'<user-uuid>'" `
--   -f /path/in/container/postgres-message-query-plans.sql

EXPLAIN (ANALYZE, BUFFERS, VERBOSE)
SELECT *
FROM messages
WHERE conversation_id = :conversation_id::uuid
  AND deleted_at IS NULL
  AND sequence_number < 9223372036854775807
ORDER BY sequence_number DESC
LIMIT 50;

EXPLAIN (ANALYZE, BUFFERS, VERBOSE)
SELECT *
FROM messages
WHERE conversation_id = :conversation_id::uuid
  AND deleted_at IS NULL
  AND sequence_number > 0
ORDER BY sequence_number ASC
LIMIT 200;

EXPLAIN (ANALYZE, BUFFERS, VERBOSE)
SELECT c.*
FROM conversations c
JOIN conversation_members cm ON cm.conversation_id = c.id
WHERE cm.user_id = :user_id::uuid
ORDER BY c.last_message_at DESC NULLS LAST, c.created_at DESC
LIMIT 50;
