const { useEffect, useMemo, useRef, useState } = React;

const API_BASE = "/api/v1";
const TABS = ["Overview", "Users", "API Tester", "Live Logs", "DB Schema", "Architecture"];

const QUICK_ENDPOINTS = [
	{ label: "Admin metrics", method: "GET", path: "/admin/metrics", body: "" },
	{ label: "Admin users", method: "GET", path: "/admin/users?page=0&size=20", body: "" },
	{ label: "Current profile", method: "GET", path: "/users/me", body: "" },
	{ label: "Conversations", method: "GET", path: "/conversations?page=0&size=20", body: "" },
	{ label: "Search messages", method: "GET", path: "/search/messages?q=hello&page=0&size=20", body: "" },
	{ label: "Upload presign", method: "POST", path: "/uploads/presign", body: '{\n  "filename": "report.pdf",\n  "size": 1024,\n  "mimeType": "application/pdf",\n  "conversationId": "uuid"\n}' }
];

const MOCK_METRICS = {
	activeConnections: 347,
	totalUsers: 12847,
	activeUsers: 12791,
	deletedUsers: 56,
	messagesLast24h: 98231,
	kafkaLag: 0,
	redisMemMB: 412,
	esPrimaryShards: 3,
	storageUsedGB: 184.3,
	uptime: "14d 7h 22m"
};

const MOCK_USERS = {
	users: [
		{ id: "52f2c5a7", username: "admin", email: "admin@example.com", displayName: "System Admin", role: "ROLE_ADMIN", lastSeenAt: "2026-04-28T03:30:00Z", createdAt: "2026-04-25T09:00:00Z", status: "ACTIVE" },
		{ id: "82b74a42", username: "nguyenvana", email: "a@example.com", displayName: "Nguyen Van A", role: "ROLE_USER", lastSeenAt: "2026-04-28T02:41:00Z", createdAt: "2026-04-25T10:10:00Z", status: "ACTIVE" },
		{ id: "3391bda8", username: "deleted-user", email: "old@example.com", displayName: "Archived User", role: "ROLE_USER", lastSeenAt: "2026-04-26T02:00:00Z", createdAt: "2026-04-25T11:14:00Z", status: "DELETED" }
	],
	page: 0,
	size: 20,
	total: 3,
	totalPages: 1
};

const MOCK_LOGS = [
	{ level: "INFO", message: "Admin metrics snapshot completed", time: "10:10:31" },
	{ level: "WARN", message: "Kafka lag near threshold on chat.search-index", time: "10:09:12" },
	{ level: "ERROR", message: "Elasticsearch retry scheduled after timeout", time: "10:08:44" },
	{ level: "INFO", message: "WebSocket session registered for WEB", time: "10:07:55" }
];

function hasAdminRole(roles = []) {
	return roles.some((role) => role === "ADMIN" || role === "ROLE_ADMIN");
}

function fmtNumber(value) {
	return new Intl.NumberFormat().format(value || 0);
}

function fmtDate(value) {
	if (!value) return "Never";
	return new Intl.DateTimeFormat(undefined, { dateStyle: "medium", timeStyle: "short" }).format(new Date(value));
}

function normalizePath(path) {
	return path.startsWith("/api/") ? path : API_BASE + (path.startsWith("/") ? path : `/${path}`);
}

function App() {
	const stored = safeJson(localStorage.getItem("chatAdminSession"));
	const [session, setSession] = useState(stored && hasAdminRole(stored.roles) ? stored : null);
	const [demoMode, setDemoMode] = useState(false);
	const [activeTab, setActiveTab] = useState("Overview");
	const [metrics, setMetrics] = useState(null);
	const [users, setUsers] = useState(MOCK_USERS);
	const [logs, setLogs] = useState([]);
	const [status, setStatus] = useState("");

	const token = session?.accessToken;

	useEffect(() => {
		if (session) {
			localStorage.setItem("chatAdminSession", JSON.stringify(session));
		} else {
			localStorage.removeItem("chatAdminSession");
		}
	}, [session]);

	useEffect(() => {
		if (!session && !demoMode) return;
		loadOverview();
	}, [session, demoMode]);

	async function api(path, options = {}) {
		const headers = { ...(options.headers || {}) };
		if (token) headers.Authorization = `Bearer ${token}`;
		if (options.body && !headers["Content-Type"]) headers["Content-Type"] = "application/json";
		const response = await fetch(normalizePath(path), { ...options, headers });
		const text = await response.text();
		const body = text ? safeJson(text, text) : null;
		if (!response.ok) {
			throw new Error(typeof body === "string" ? body : body?.message || body?.error || `HTTP ${response.status}`);
		}
		return body;
	}

	async function loadOverview() {
		if (demoMode) {
			setMetrics(MOCK_METRICS);
			setLogs(MOCK_LOGS);
			return;
		}
		try {
			setMetrics(await api("/admin/metrics"));
			setStatus("");
		} catch (error) {
			setStatus(error.message);
		}
	}

	function startDemo() {
		setDemoMode(true);
		setSession({
			accessToken: "demo-token",
			refreshToken: "demo-refresh",
			tokenType: "Bearer",
			deviceType: "WEB",
			roles: ["ROLE_ADMIN"]
		});
		setMetrics(MOCK_METRICS);
		setUsers(MOCK_USERS);
		setLogs(MOCK_LOGS);
		setActiveTab("Overview");
	}

	function logout() {
		setSession(null);
		setDemoMode(false);
		setMetrics(null);
		setLogs([]);
	}

	if (!session) {
		return <LoginScreen onLogin={setSession} onDemo={startDemo} />;
	}

	return (
		<div>
			<Style />
			<header className="topbar">
				<div>
					<p className="eyebrow">Chat System</p>
					<h1>Admin Console</h1>
				</div>
				<div className="top-actions">
					{demoMode && <span className="pill accent">Demo Mode</span>}
					<button className="secondary" onClick={loadOverview}>Refresh</button>
					<button onClick={logout}>Sign out</button>
				</div>
			</header>

			<nav className="tabs" aria-label="Admin sections">
				{TABS.map((tab) => (
					<button key={tab} className={activeTab === tab ? "active" : ""} onClick={() => setActiveTab(tab)}>
						{tab}
					</button>
				))}
			</nav>

			<main>
				{status && <div className="notice">{status}</div>}
				{activeTab === "Overview" && <Overview metrics={metrics || MOCK_METRICS} logs={logs} />}
				{activeTab === "Users" && <UsersTab api={api} demoMode={demoMode} users={users} setUsers={setUsers} />}
				{activeTab === "API Tester" && <ApiTester token={token} demoMode={demoMode} />}
				{activeTab === "Live Logs" && <LiveLogs token={token} demoMode={demoMode} logs={logs} setLogs={setLogs} />}
				{activeTab === "DB Schema" && <DbSchema />}
				{activeTab === "Architecture" && <Architecture />}
			</main>
		</div>
	);
}

function LoginScreen({ onLogin, onDemo }) {
	const [email, setEmail] = useState("");
	const [password, setPassword] = useState("");
	const [error, setError] = useState("");
	const [loading, setLoading] = useState(false);

	async function submit(event) {
		event.preventDefault();
		setError("");
		setLoading(true);
		try {
			const response = await fetch(`${API_BASE}/auth/login`, {
				method: "POST",
				headers: { "Content-Type": "application/json" },
				body: JSON.stringify({ email, password, deviceType: "WEB" })
			});
			const body = await response.json().catch(() => ({}));
			if (!response.ok) throw new Error(body.message || body.error || "Login failed");
			if (!hasAdminRole(body.roles)) throw new Error("This account is not allowed to use the admin console.");
			onLogin(body);
		} catch (err) {
			setError(err.message);
		} finally {
			setLoading(false);
		}
	}

	return (
		<div className="login-shell">
			<Style />
			<section className="login-panel">
				<p className="eyebrow">Chat System</p>
				<h1>Admin Console</h1>
				<form onSubmit={submit}>
					<label>Email<input value={email} onChange={(e) => setEmail(e.target.value)} type="email" autoComplete="username" required /></label>
					<label>Password<input value={password} onChange={(e) => setPassword(e.target.value)} type="password" autoComplete="current-password" required /></label>
					{error && <div className="notice error">{error}</div>}
					<div className="login-actions">
						<button type="submit" disabled={loading}>{loading ? "Signing in..." : "Sign in"}</button>
						<button type="button" className="secondary" onClick={onDemo}>Demo Mode</button>
					</div>
				</form>
			</section>
		</div>
	);
}

function Overview({ metrics, logs }) {
	const cards = [
		["Active connections", fmtNumber(metrics.activeConnections)],
		["Total users", fmtNumber(metrics.totalUsers)],
		["Messages last 24h", fmtNumber(metrics.messagesLast24h)],
		["Storage used", `${metrics.storageUsedGB || 0} GB`],
		["Kafka lag", fmtNumber(metrics.kafkaLag)],
		["Redis memory", `${metrics.redisMemMB || 0} MB`],
		["ES shards", fmtNumber(metrics.esPrimaryShards)],
		["Uptime", metrics.uptime || "Unknown"]
	];
	return (
		<div className="stack">
			<section className="metric-grid">
				{cards.map(([label, value]) => <MetricCard key={label} label={label} value={value} />)}
			</section>
			<section className="split">
				<div className="panel">
					<h2>Session Policy</h2>
					<div className="policy-grid">
						<span>Mobile</span><strong>1 active session per user</strong>
						<span>Web</span><strong>1 active session per user</strong>
						<span>Same device login</span><strong>FORCE_LOGOUT then replace</strong>
						<span>Phone plus web</span><strong>Allowed simultaneously</strong>
					</div>
				</div>
				<div className="panel">
					<h2>Kafka Health</h2>
					<div className="health-line"><span className={metrics.kafkaLag > 1000 ? "dot bad" : "dot ok"}></span><span>Consumer lag: {fmtNumber(metrics.kafkaLag)}</span></div>
					<div className="topic-list">
						{["chat.messages", "chat.delivery-status", "chat.presence", "chat.notifications", "chat.search-index"].map((topic) => <span key={topic}>{topic}</span>)}
					</div>
				</div>
			</section>
			<section className="panel">
				<h2>Recent Logs</h2>
				<LogList logs={logs.slice(0, 6)} />
			</section>
		</div>
	);
}

function MetricCard({ label, value }) {
	return <article className="metric-card"><span>{label}</span><strong>{value}</strong></article>;
}

function UsersTab({ api, demoMode, users, setUsers }) {
	const [query, setQuery] = useState("");
	const [page, setPage] = useState(0);
	const [loading, setLoading] = useState(false);
	const [error, setError] = useState("");

	useEffect(() => {
		const id = setTimeout(() => loadUsers(0), 250);
		return () => clearTimeout(id);
	}, [query, demoMode]);

	async function loadUsers(nextPage = page) {
		setPage(nextPage);
		if (demoMode) {
			const filtered = MOCK_USERS.users.filter((user) => [user.username, user.email, user.displayName].join(" ").toLowerCase().includes(query.toLowerCase()));
			setUsers({ ...MOCK_USERS, users: filtered, total: filtered.length, totalPages: 1, page: 0 });
			return;
		}
		setLoading(true);
		setError("");
		try {
			const qs = new URLSearchParams({ page: String(nextPage), size: "20" });
			if (query.trim()) qs.set("q", query.trim());
			setUsers(await api(`/admin/users?${qs}`));
		} catch (err) {
			setError(err.message);
		} finally {
			setLoading(false);
		}
	}

	return (
		<section className="panel">
			<div className="section-head">
				<div>
					<h2>Users</h2>
					<p>{fmtNumber(users.total)} accounts</p>
				</div>
				<input className="search" value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search username, email, display name" />
			</div>
			{error && <div className="notice error">{error}</div>}
			<div className="table-wrap">
				<table>
					<thead><tr><th>User</th><th>Email</th><th>Role</th><th>Status</th><th>Last seen</th><th>Created</th></tr></thead>
					<tbody>
						{users.users.map((user) => (
							<tr key={user.id}>
								<td><strong>{user.displayName || user.username}</strong><span>@{user.username}</span></td>
								<td>{user.email}</td>
								<td><span className="pill">{user.role}</span></td>
								<td><span className={user.status === "ACTIVE" ? "pill ok" : "pill bad"}>{user.status}</span></td>
								<td>{fmtDate(user.lastSeenAt)}</td>
								<td>{fmtDate(user.createdAt)}</td>
							</tr>
						))}
					</tbody>
				</table>
				{!users.users.length && <div className="empty">{loading ? "Loading..." : "No users found"}</div>}
			</div>
			<div className="pager">
				<button className="secondary" disabled={page <= 0 || loading} onClick={() => loadUsers(page - 1)}>Previous</button>
				<span>Page {users.page + 1} of {Math.max(users.totalPages, 1)}</span>
				<button className="secondary" disabled={page + 1 >= users.totalPages || loading} onClick={() => loadUsers(page + 1)}>Next</button>
			</div>
		</section>
	);
}

function ApiTester({ token, demoMode }) {
	const [method, setMethod] = useState("GET");
	const [path, setPath] = useState("/admin/metrics");
	const [body, setBody] = useState("");
	const [result, setResult] = useState(null);
	const [loading, setLoading] = useState(false);

	function choose(endpoint) {
		setMethod(endpoint.method);
		setPath(endpoint.path);
		setBody(endpoint.body);
		setResult(null);
	}

	async function run() {
		if (demoMode) {
			setResult({ status: 200, latency: 12, body: path.includes("users") ? MOCK_USERS : MOCK_METRICS });
			return;
		}
		const started = performance.now();
		setLoading(true);
		try {
			const headers = { Authorization: `Bearer ${token}` };
			const request = { method, headers };
			if (!["GET", "HEAD"].includes(method) && body.trim()) {
				headers["Content-Type"] = "application/json";
				request.body = body;
			}
			const response = await fetch(normalizePath(path), request);
			const text = await response.text();
			setResult({ status: response.status, latency: Math.round(performance.now() - started), body: safeJson(text, text) });
		} catch (err) {
			setResult({ status: "network_error", latency: Math.round(performance.now() - started), body: err.message });
		} finally {
			setLoading(false);
		}
	}

	return (
		<section className="split tester">
			<div className="panel quick-list">
				<h2>Quick Endpoints</h2>
				{QUICK_ENDPOINTS.map((endpoint) => <button key={endpoint.label} className="endpoint" onClick={() => choose(endpoint)}><span>{endpoint.method}</span>{endpoint.label}</button>)}
			</div>
			<div className="panel">
				<h2>Request</h2>
				<div className="request-line">
					<select value={method} onChange={(e) => setMethod(e.target.value)}>
						{["GET", "POST", "PUT", "DELETE"].map((verb) => <option key={verb}>{verb}</option>)}
					</select>
					<input value={path} onChange={(e) => setPath(e.target.value)} />
					<button onClick={run} disabled={loading}>{loading ? "Sending..." : "Send"}</button>
				</div>
				<textarea value={body} onChange={(e) => setBody(e.target.value)} placeholder="JSON body" rows="8" />
				{result && (
					<div className="response-box">
						<div><span>Status {result.status}</span><span>{result.latency} ms</span></div>
						<pre>{typeof result.body === "string" ? result.body : JSON.stringify(result.body, null, 2)}</pre>
					</div>
				)}
			</div>
		</section>
	);
}

function LiveLogs({ token, demoMode, logs, setLogs }) {
	const [level, setLevel] = useState("ALL");
	const [streaming, setStreaming] = useState(false);
	const abortRef = useRef(null);

	useEffect(() => () => abortRef.current?.abort(), []);

	async function start() {
		if (demoMode) {
			setLogs(MOCK_LOGS.filter((log) => level === "ALL" || log.level === level));
			return;
		}
		abortRef.current?.abort();
		const abort = new AbortController();
		abortRef.current = abort;
		setStreaming(true);
		try {
			const qs = level === "ALL" ? "" : `?level=${level}`;
			const response = await fetch(`${API_BASE}/admin/logs/stream${qs}`, {
				headers: { Authorization: `Bearer ${token}` },
				signal: abort.signal
			});
			const reader = response.body.getReader();
			const decoder = new TextDecoder();
			let buffer = "";
			while (true) {
				const { value, done } = await reader.read();
				if (done) break;
				buffer += decoder.decode(value, { stream: true });
				const chunks = buffer.split("\n\n");
				buffer = chunks.pop();
				chunks.forEach((chunk) => {
					const dataLine = chunk.split("\n").find((line) => line.startsWith("data:"));
					if (!dataLine) return;
					const parsed = safeJson(dataLine.slice(5).trim(), null);
					if (parsed) setLogs((current) => [parsed, ...current].slice(0, 100));
				});
			}
		} catch (err) {
			if (!abort.signal.aborted) {
				setLogs((current) => [{ level: "ERROR", message: err.message, time: new Date().toLocaleTimeString() }, ...current]);
			}
		} finally {
			setStreaming(false);
		}
	}

	function stop() {
		abortRef.current?.abort();
		setStreaming(false);
	}

	const filtered = logs.filter((log) => level === "ALL" || log.level === level);
	return (
		<section className="panel">
			<div className="section-head">
				<div><h2>Live Logs</h2><p>{streaming ? "Streaming" : "Idle"}</p></div>
				<div className="controls">
					<select value={level} onChange={(e) => setLevel(e.target.value)}>{["ALL", "INFO", "WARN", "ERROR"].map((item) => <option key={item}>{item}</option>)}</select>
					<button onClick={start}>Start</button>
					<button className="secondary" onClick={stop}>Stop</button>
				</div>
			</div>
			<LogList logs={filtered} />
		</section>
	);
}

function LogList({ logs }) {
	if (!logs.length) return <div className="empty">No log events</div>;
	return <div className="log-list">{logs.map((log, index) => <div key={index} className="log-row"><span className={`level ${log.level}`}>{log.level}</span><span>{log.time || fmtDate(log.timestamp)}</span><p>{log.message || JSON.stringify(log)}</p></div>)}</div>;
}

function DbSchema() {
	const tables = [
		["users", "id, username, email, password_hash, display_name, avatar_url, fcm tokens, role, timestamps"],
		["conversations", "id, type, name, avatar_url, created_by, last_message_at"],
		["conversation_members", "conversation_id, user_id, role, joined_at, last_read_seq"],
		["messages", "id, conversation_id, sender_id, type, content, metadata, sequence_number, status, expires_at"],
		["message_delivery", "message_id, user_id, status, updated_at"]
	];
	const redis = ["session:{userId}:MOBILE", "session:{userId}:WEB", "presence:{userId}", "seq:{conversationId}", "rate:{userId}", "token:refresh:{userId}:{deviceType}"];
	return (
		<div className="split">
			<section className="panel"><h2>PostgreSQL Tables</h2>{tables.map(([name, fields]) => <div className="schema-row" key={name}><strong>{name}</strong><span>{fields}</span></div>)}</section>
			<section className="panel"><h2>Redis Keys</h2>{redis.map((key) => <code className="key-line" key={key}>{key}</code>)}</section>
		</div>
	);
}

function Architecture() {
	const stack = ["Spring Boot 3 / Java 21", "WebSocket STOMP", "Apache Kafka", "PostgreSQL 16", "Redis 7", "MinIO", "Elasticsearch 8", "FCM"];
	const flow = ["Client sends message", "Persist PostgreSQL", "Publish chat.messages", "Kafka fan-out", "Redis session lookup", "WebSocket delivery or FCM"];
	return (
		<div className="stack">
			<section className="metric-grid">{stack.map((item) => <article className="metric-card" key={item}><span>Component</span><strong>{item}</strong></article>)}</section>
			<section className="panel"><h2>Message Flow</h2><div className="flow">{flow.map((item) => <span key={item}>{item}</span>)}</div></section>
			<section className="panel"><h2>Kafka Topics</h2><div className="topic-table">{["chat.messages", "chat.delivery-status", "chat.presence", "chat.notifications", "chat.search-index", "chat.typing"].map((topic) => <div key={topic}><strong>{topic}</strong><span>partitioned operational event stream</span></div>)}</div></section>
		</div>
	);
}

function safeJson(value, fallback = null) {
	try {
		return JSON.parse(value);
	} catch {
		return fallback;
	}
}

function Style() {
	return (
		<style>{`
			:root { color-scheme: light; --bg:#f4f7fb; --ink:#162033; --muted:#65728a; --line:#d9e0ea; --panel:#ffffff; --accent:#176b87; --accent-2:#7a3f73; --ok:#19764a; --bad:#b42318; --warn:#b7791f; }
			* { box-sizing: border-box; }
			body { margin:0; font-family: Inter, ui-sans-serif, system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; background:var(--bg); color:var(--ink); }
			button, input, select, textarea { font:inherit; }
			button { border:0; background:var(--accent); color:white; border-radius:6px; padding:10px 14px; cursor:pointer; font-weight:700; }
			button:disabled { opacity:.55; cursor:not-allowed; }
			button.secondary { background:#e7edf5; color:var(--ink); }
			.topbar { display:flex; align-items:center; justify-content:space-between; gap:20px; padding:24px 32px 18px; background:white; border-bottom:1px solid var(--line); }
			.topbar h1, .login-panel h1 { margin:0; font-size:28px; letter-spacing:0; }
			.eyebrow { margin:0 0 4px; color:var(--accent); font-weight:800; text-transform:uppercase; font-size:12px; }
			.top-actions, .controls, .login-actions, .pager, .request-line { display:flex; align-items:center; gap:10px; flex-wrap:wrap; }
			.tabs { display:flex; gap:6px; padding:12px 32px; background:#eef3f8; border-bottom:1px solid var(--line); overflow:auto; }
			.tabs button { background:transparent; color:var(--muted); white-space:nowrap; }
			.tabs button.active { background:white; color:var(--ink); box-shadow:0 1px 2px rgba(15,23,42,.08); }
			main { padding:24px 32px 42px; max-width:1480px; margin:0 auto; }
			.stack { display:grid; gap:18px; }
			.metric-grid { display:grid; grid-template-columns:repeat(4,minmax(0,1fr)); gap:14px; }
			.metric-card, .panel, .login-panel { background:var(--panel); border:1px solid var(--line); border-radius:8px; box-shadow:0 1px 2px rgba(15,23,42,.04); }
			.metric-card { padding:18px; min-height:100px; display:flex; flex-direction:column; justify-content:space-between; }
			.metric-card span, .section-head p, td span, .policy-grid span { color:var(--muted); font-size:13px; }
			.metric-card strong { font-size:25px; letter-spacing:0; overflow-wrap:anywhere; }
			.panel { padding:18px; min-width:0; }
			.panel h2 { margin:0 0 14px; font-size:18px; letter-spacing:0; }
			.split { display:grid; grid-template-columns:1fr 1fr; gap:18px; align-items:start; }
			.policy-grid { display:grid; grid-template-columns:minmax(130px,.6fr) 1fr; gap:12px; }
			.health-line { display:flex; gap:8px; align-items:center; margin-bottom:14px; }
			.dot { width:10px; height:10px; border-radius:999px; display:inline-block; }
			.ok, .dot.ok { color:var(--ok); background:#e7f6ee; }
			.bad, .dot.bad { color:var(--bad); background:#fde8e5; }
			.topic-list, .flow { display:flex; flex-wrap:wrap; gap:8px; }
			.topic-list span, .flow span, .pill { border:1px solid var(--line); background:#f7f9fc; border-radius:999px; padding:6px 9px; font-size:12px; font-weight:700; color:var(--muted); }
			.pill.accent { color:white; background:var(--accent-2); border-color:var(--accent-2); }
			.section-head { display:flex; align-items:center; justify-content:space-between; gap:16px; margin-bottom:14px; }
			.section-head h2, .section-head p { margin:0; }
			input, select, textarea { border:1px solid var(--line); border-radius:6px; padding:10px 11px; background:white; color:var(--ink); min-width:0; }
			textarea { width:100%; resize:vertical; margin-top:12px; font-family:ui-monospace, SFMono-Regular, Consolas, monospace; }
			.search { width:min(420px, 100%); }
			.table-wrap { overflow:auto; border:1px solid var(--line); border-radius:8px; }
			table { width:100%; border-collapse:collapse; min-width:880px; }
			th, td { text-align:left; padding:12px 14px; border-bottom:1px solid var(--line); vertical-align:top; }
			th { color:var(--muted); font-size:12px; text-transform:uppercase; background:#f7f9fc; }
			td strong, td span { display:block; }
			.empty, .notice { padding:14px; color:var(--muted); }
			.notice { background:#fff8e7; border:1px solid #f3d38b; border-radius:8px; margin-bottom:14px; color:#7a4d00; }
			.notice.error { background:#fde8e5; color:var(--bad); border-color:#f6bbb5; }
			.pager { justify-content:flex-end; margin-top:14px; }
			.quick-list { display:grid; gap:8px; }
			.endpoint { display:flex; justify-content:flex-start; align-items:center; gap:10px; background:#f7f9fc; color:var(--ink); border:1px solid var(--line); text-align:left; }
			.endpoint span { color:var(--accent); min-width:56px; }
			.tester { grid-template-columns:320px 1fr; }
			.request-line { display:grid; grid-template-columns:120px 1fr auto; }
			.response-box { margin-top:14px; border:1px solid var(--line); border-radius:8px; overflow:hidden; }
			.response-box div { display:flex; justify-content:space-between; padding:10px 12px; background:#f7f9fc; border-bottom:1px solid var(--line); }
			pre { margin:0; padding:14px; white-space:pre-wrap; overflow:auto; font-family:ui-monospace, SFMono-Regular, Consolas, monospace; font-size:13px; }
			.log-list { display:grid; gap:8px; }
			.log-row { display:grid; grid-template-columns:70px 90px 1fr; gap:10px; padding:10px 0; border-bottom:1px solid var(--line); align-items:start; }
			.log-row p { margin:0; overflow-wrap:anywhere; }
			.level { font-weight:800; font-size:12px; }
			.level.INFO { color:var(--ok); } .level.WARN { color:var(--warn); } .level.ERROR { color:var(--bad); }
			.schema-row { display:grid; gap:4px; padding:12px 0; border-bottom:1px solid var(--line); }
			.schema-row span { color:var(--muted); overflow-wrap:anywhere; }
			.key-line { display:block; padding:10px; margin-bottom:8px; background:#f7f9fc; border:1px solid var(--line); border-radius:6px; overflow-wrap:anywhere; }
			.topic-table { display:grid; gap:0; border:1px solid var(--line); border-radius:8px; overflow:hidden; }
			.topic-table div { display:grid; grid-template-columns:240px 1fr; gap:12px; padding:12px; border-bottom:1px solid var(--line); }
			.topic-table div:last-child { border-bottom:0; }
			.login-shell { min-height:100vh; display:grid; place-items:center; padding:24px; background:linear-gradient(135deg,#eef3f8,#ffffff 60%,#eaf5f0); }
			.login-panel { width:min(440px, 100%); padding:28px; }
			.login-panel form { display:grid; gap:14px; margin-top:22px; }
			.login-panel label { display:grid; gap:7px; font-weight:700; color:var(--muted); }
			@media (max-width: 980px) { .metric-grid, .split, .tester { grid-template-columns:1fr 1fr; } .request-line { grid-template-columns:1fr; } }
			@media (max-width: 720px) { .topbar, .section-head { align-items:flex-start; flex-direction:column; } main, .topbar, .tabs { padding-left:16px; padding-right:16px; } .metric-grid, .split, .tester { grid-template-columns:1fr; } .log-row { grid-template-columns:64px 1fr; } .log-row p { grid-column:1 / -1; } .topic-table div { grid-template-columns:1fr; } }
		`}</style>
	);
}

ReactDOM.createRoot(document.getElementById("root")).render(<App />);
