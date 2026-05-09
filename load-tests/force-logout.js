import ws from "k6/ws";
import { check, sleep } from "k6";

export const options = {
  vus: Number(__ENV.FORCE_LOGOUT_VUS || 10),
  iterations: Number(__ENV.FORCE_LOGOUT_ITERATIONS || 100),
  thresholds: {
    checks: ["rate>0.95"],
  },
};

const wsUrl = __ENV.WS_URL || "ws://localhost:8080/ws";
const mobileToken = __ENV.MOBILE_ACCESS_TOKEN || __ENV.ACCESS_TOKEN;
const webToken = __ENV.WEB_ACCESS_TOKEN || __ENV.ACCESS_TOKEN;

function connectAndHold(token, holdMs) {
  let forceLogoutSeen = false;
  const response = ws.connect(`${wsUrl}?token=${token}`, {}, socket => {
    socket.on("open", () => {
      socket.send("CONNECT\naccept-version:1.2\nheart-beat:30000,30000\n\n\u0000");
      socket.send("SUBSCRIBE\nid:system\ndestination:/user/queue/system\n\n\u0000");
    });
    socket.on("message", message => {
      if (message.includes("FORCE_LOGOUT")) {
        forceLogoutSeen = true;
        socket.close();
      }
    });
    socket.setTimeout(() => socket.close(), holdMs);
  });
  return { response, forceLogoutSeen };
}

export default function () {
  const firstMobile = connectAndHold(mobileToken, 3000);
  sleep(0.2);
  const secondMobile = connectAndHold(mobileToken, 1000);
  const web = connectAndHold(webToken, 1000);

  check(firstMobile.response, { "first mobile upgraded": r => r && r.status === 101 });
  check(secondMobile.response, { "second mobile upgraded": r => r && r.status === 101 });
  check(web.response, { "web upgraded": r => r && r.status === 101 });
}
