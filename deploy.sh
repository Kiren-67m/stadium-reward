#!/bin/bash
# Stop the old rewarding app and start the jar from this build.
set -e

APP_DIR=$(cd "$(dirname "$0")" && pwd)
JAR="$APP_DIR/target/stadium-reward-0.0.1-SNAPSHOT.jar"
PID_FILE="$APP_DIR/app.pid"
LOG_FILE="$APP_DIR/app.log"

if [ ! -f "$JAR" ]; then
    echo "Jar not found: $JAR"
    exit 1
fi

if [ -f "$PID_FILE" ]; then
    old=$(cat "$PID_FILE")
    if kill -0 "$old" 2>/dev/null; then
        kill "$old" || true
        sleep 2
    fi
fi

# The pid file can be stale after a reboot. Stop the jar by name.
# The week 6 app still listens on 8080, so stop that jar too.
pkill -f 'stadium-reward-0.0.1-SNAPSHOT.jar' || true
pkill -f 'mwccdc-0.0.1-SNAPSHOT.jar' || true
sleep 1

# Keep the deployed process running after Jenkins finishes the build.
JENKINS_NODE_COOKIE=stadium-reward nohup java -jar "$JAR" </dev/null > "$LOG_FILE" 2>&1 &
APP_PID=$!
echo "$APP_PID" > "$PID_FILE"

for ((attempt = 0; attempt < 30; attempt++)); do
    if ! kill -0 "$APP_PID" 2>/dev/null; then
        break
    fi
    if wget -q --timeout=3 --tries=1 -O "$APP_DIR/wget-check.html" http://127.0.0.1:8080/ \
            && grep -q '<title>Preference Page</title>' "$APP_DIR/wget-check.html"; then
        echo "Reward app is up"
        head -20 "$APP_DIR/wget-check.html"
        exit 0
    fi
    sleep 2
done

echo "Reward app did not start"
tail -40 "$LOG_FILE" || true
exit 1
