# Phase 12 Load Tests

These k6 scripts exercise the Phase 12 acceptance targets once Docker-backed services are running.

## Prerequisites

- Start infrastructure and app:

```powershell
docker compose --profile app --profile monitoring up --build
```

- Export tokens and IDs for the test users/conversations you seed through the API:

```powershell
$env:BASE_URL = "http://localhost:8080"
$env:WS_URL = "ws://localhost:8080/ws"
$env:ACCESS_TOKEN = "<jwt>"
$env:MOBILE_ACCESS_TOKEN = "<mobile jwt>"
$env:WEB_ACCESS_TOKEN = "<web jwt>"
$env:CONVERSATION_ID = "<conversation uuid>"
```

## Scripts

```powershell
k6 run load-tests/ws-connect.js
k6 run load-tests/message-latency.js
k6 run load-tests/search-load.js
k6 run load-tests/force-logout.js
```

Prometheus metrics are exposed at `GET /actuator/prometheus`. The bundled Prometheus service scrapes the app at `app:8080`.
Grafana is available at `http://localhost:3000` with `admin/admin`. The provisioned "Chat Server Overview" dashboard includes active WebSocket sessions, message rate, Kafka consumer lag, Redis memory, delivery latency, search indexing lag, and search p95.

Key app metrics:

- `chat_ws_active_sessions{deviceType="MOBILE|WEB"}`
- `chat_ws_force_logout_total`
- `chat_messages_published_total`
- `chat_messages_fanout_total`
- `chat_message_delivery_latency_seconds`
- `chat_search_index_lag_seconds`
- `chat_search_request_duration_seconds`

Exporter metrics used by the dashboard:

- `kafka_consumergroup_lag`
- `redis_memory_used_bytes`
- `redis_memory_max_bytes`

## Runtime Profiling

Redis memory profile after a 10K WebSocket run:

```powershell
.\monitoring\redis-memory-profile.ps1
```

PostgreSQL query plans after seeding realistic messages:

```powershell
docker cp monitoring/postgres-message-query-plans.sql chat-postgres:/tmp/postgres-message-query-plans.sql
docker exec -i chat-postgres psql -U chatapp -d chatapp -v conversation_id="'<conversation-uuid>'" -v user_id="'<user-uuid>'" -f /tmp/postgres-message-query-plans.sql
```

For the 10,000 connection target, run `ws-connect.js` from a machine with enough file descriptors and ephemeral ports. On Windows, Docker Desktop limits may become the bottleneck before the app.
