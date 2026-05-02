#!/usr/bin/env bash
set -uo pipefail
source "$(dirname "$0")/../test-helpers.sh"
[[ -z "${SYNAPSE_API_KEY:-}" ]] && echo "Set SYNAPSE_API_KEY" && exit 1
BASE_URL="http://localhost:4013"

export JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home -v 17 2>/dev/null || echo /Library/Java/JavaVirtualMachines/jdk-17.0.2.jdk/Contents/Home)}"
# Prefer IPv6 so Java HttpClient resolves localhost to ::1 (required for Docker on macOS)
export MAVEN_OPTS="${MAVEN_OPTS:-} -Djava.net.preferIPv6Addresses=true"

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
SDK_DIR="$SCRIPT_DIR/../pyrx-synapse-java"
MVN="$SDK_DIR/mvnw"

cd "$SCRIPT_DIR"

echo "Building SDK..."
cd "$SDK_DIR" && ./mvnw install -q -DskipTests > /dev/null 2>&1
cd "$SCRIPT_DIR"

echo "Building Spring app..."
$MVN package -q -DskipTests > /dev/null 2>&1

echo "Starting Spring server on port 4013..."
$MVN spring-boot:run -q -Dspring-boot.run.jvmArguments="-Djava.net.preferIPv6Addresses=true -Dserver.port=4013" > /dev/null 2>&1 &
SERVER_PID=$!
trap "kill $SERVER_PID 2>/dev/null; wait $SERVER_PID 2>/dev/null" EXIT

wait_for_server "$BASE_URL" 30 || exit 1
echo "Server ready. Running tests..."
run_tests_standard
print_results
