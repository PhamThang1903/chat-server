import http from "k6/http";
import { check, sleep } from "k6";

export const options = {
  scenarios: {
    messages: {
      executor: "constant-arrival-rate",
      rate: Number(__ENV.MESSAGE_RATE || 100),
      timeUnit: "1s",
      duration: __ENV.DURATION || "5m",
      preAllocatedVUs: Number(__ENV.PREALLOCATED_VUS || 100),
      maxVUs: Number(__ENV.MAX_VUS || 1000),
    },
  },
  thresholds: {
    http_req_duration: ["p(95)<200"],
    checks: ["rate>0.99"],
  },
};

const baseUrl = __ENV.BASE_URL || "http://localhost:8080";
const token = __ENV.ACCESS_TOKEN;
const conversationId = __ENV.CONVERSATION_ID;

export default function () {
  const payload = JSON.stringify({
    type: "TEXT",
    content: `load-test-${__VU}-${__ITER}-${Date.now()}`,
    clientTempId: `k6-${__VU}-${__ITER}-${Date.now()}`,
  });
  const response = http.post(`${baseUrl}/api/v1/conversations/${conversationId}/messages`, payload, {
    headers: {
      Authorization: `Bearer ${token}`,
      "Content-Type": "application/json",
    },
  });
  check(response, { "message accepted": r => r.status === 201 });
  sleep(0.1);
}
