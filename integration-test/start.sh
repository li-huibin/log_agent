#!/bin/bash

echo "=== Log Agent Integration Test ==="

PROJECT_ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
AGENT_JAR="$PROJECT_ROOT/target/log-agent-1.0.0.jar"
TEST_APP_DIR="$(dirname "$0")/test-app"
MOCK_SERVER_DIR="$(dirname "$0")/mock-server"

echo "Project root: $PROJECT_ROOT"
echo "Agent JAR: $AGENT_JAR"

# 检查agent jar是否存在
if [ ! -f "$AGENT_JAR" ]; then
    echo "Building log-agent..."
    cd "$PROJECT_ROOT"
    mvn clean package -DskipTests
fi

# 构建mock server
echo "Building mock-server..."
cd "$MOCK_SERVER_DIR"
mvn clean package -DskipTests
MOCK_SERVER_JAR="$MOCK_SERVER_DIR/target/mock-server-1.0.0.jar"

# 构建test app
echo "Building test-app..."
cd "$TEST_APP_DIR"
mvn clean package -DskipTests
TEST_APP_JAR="$TEST_APP_DIR/target/test-app-1.0.0.jar"

# 启动mock server
echo "Starting mock-server on port 8324..."
cd "$MOCK_SERVER_DIR"
java -jar "$MOCK_SERVER_JAR" &
MOCK_PID=$!
sleep 5

# 启动test app with agent
echo "Starting test-app with log-agent..."
cd "$TEST_APP_DIR"
java -javaagent:"$AGENT_JAR" -jar "$TEST_APP_JAR" &
TEST_PID=$!

echo ""
echo "=== Test Environment Started ==="
echo "Mock Server PID: $MOCK_PID (port 8324)"
echo "Test App PID: $TEST_PID (port 8081)"
echo ""
echo "Test endpoints:"
echo "  - http://localhost:8081/api/test?name=John"
echo "  - http://localhost:8081/api/error"
echo "  - http://localhost:8081/api/trace"
echo ""
echo "Check received logs:"
echo "  - curl http://localhost:8324/api/logs/count"
echo "  - curl http://localhost:8324/api/logs/all"
echo ""
echo "Press Ctrl+C to stop..."

trap "echo 'Stopping...'; kill $MOCK_PID $TEST_PID; exit 0" INT TERM

wait
