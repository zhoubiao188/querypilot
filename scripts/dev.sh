#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

if [ -z "${JAVA_HOME:-}" ]; then
  JAVA_HOME="$(/usr/libexec/java_home -v 17 2>/dev/null || /usr/libexec/java_home -v 19 2>/dev/null || true)"
  export JAVA_HOME
fi

mkdir -p .run

echo "==> building backend"
mvn -q -DskipTests package

echo "==> starting agent-service (:8081)"
nohup java -jar agent-service/target/agent-service-1.0.0.jar > .run/agent.log 2>&1 &
echo $! > .run/agent.pid

echo "==> starting gateway (:8080)"
nohup java -jar gateway/target/gateway-1.0.0.jar > .run/gateway.log 2>&1 &
echo $! > .run/gateway.pid

if [ ! -d web-react/node_modules ]; then
  echo "==> installing frontend dependencies"
  (cd web-react && npm install --no-audit --no-fund)
fi

echo "==> starting web (:5173)"
(cd web-react && nohup npm run dev -- --host 127.0.0.1 > ../.run/web.log 2>&1 & echo $! > ../.run/web.pid)

cat <<'EOF'

QueryPilot is starting:
  Agent   http://localhost:8081/api/health
  Gateway http://localhost:8080/api/health
  Web     http://127.0.0.1:5173

Logs:   .run/*.log
Stop:   ./scripts/stop.sh
EOF
