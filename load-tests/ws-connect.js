import ws from "k6/ws";
import { check, sleep } from "k6";

export const options = {
  scenarios: {
    websocket_connections: {
      executor: "ramping-vus",
      stages: [
        { duration: "2m", target: Number(__ENV.WS_TARGET || 1000) },
        { duration: "10m", target: Number(__ENV.WS_TARGET || 1000) },
        { duration: "2m", target: 0 },
      ],
    },
  },
  thresholds: {
    checks: ["rate>0.99"],
  },
};

const wsUrl = __ENV.WS_URL || "ws://localhost:8080/ws";
const token = __ENV.ACCESS_TOKEN;

export default function () {
  const url = `${wsUrl}?token=${token}`;
  const response = ws.connect(url, {}, socket => {
    socket.on("open", () => {
      socket.send("CONNECT\naccept-version:1.2\nheart-beat:30000,30000\n\n\u0000");
      socket.send("SUBSCRIBE\nid:messages\ndestination:/user/queue/messages\n\n\u0000");
      socket.setInterval(() => {
        socket.send("SEND\ndestination:/app/presence.heartbeat\ncontent-type:application/json\n\n{}\u0000");
      }, 30000);
    });
    socket.setTimeout(() => socket.close(), Number(__ENV.WS_HOLD_MS || 600000));
  });
  check(response, { "websocket upgraded": r => r && r.status === 101 });
  sleep(1);
}
