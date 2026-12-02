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

nohup java -jar "$JAR" > "$LOG_FILE" 2>&1 &
echo $! > "$PID_FILE"

for _ in 1 2 3 4 5 6 7 8 9 10 11 12; do
    if wget -qO- http://localhost:8080/ > "$APP_DIR/wget-check.html"; then
        echo "Reward app is up"
        head -20 "$APP_DIR/wget-check.html"
        exit 0
    fi
    sleep 2
done

echo "Reward app did not start"
tail -40 "$LOG_FILE" || true
exit 1
