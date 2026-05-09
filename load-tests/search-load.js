import http from "k6/http";
import { check } from "k6";

export const options = {
  scenarios: {
    search: {
      executor: "constant-arrival-rate",
      rate: Number(__ENV.SEARCH_RATE || 50),
      timeUnit: "1s",
      duration: __ENV.DURATION || "5m",
      preAllocatedVUs: Number(__ENV.PREALLOCATED_VUS || 50),
      maxVUs: Number(__ENV.MAX_VUS || 500),
    },
  },
  thresholds: {
    http_req_duration: ["p(95)<300"],
    checks: ["rate>0.99"],
  },
};

const baseUrl = __ENV.BASE_URL || "http://localhost:8080";
const token = __ENV.ACCESS_TOKEN;
const query = encodeURIComponent(__ENV.SEARCH_QUERY || "load-test");
const conversationId = __ENV.CONVERSATION_ID;

export default function () {
  const scope = conversationId ? `&conversationId=${conversationId}` : "";
  const response = http.get(`${baseUrl}/api/v1/search/messages?q=${query}${scope}&page=0&size=20`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  check(response, {
    "search ok": r => r.status === 200,
    "has results array": r => Array.isArray(r.json("results")),
  });
}
