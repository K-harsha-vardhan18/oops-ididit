#!/bin/sh
# Builds the app if needed and starts it. Needs only Java 21 or newer.
#   scripts/run.sh          http://localhost:8080
#   scripts/run.sh 8090     another port (or set SERVER_PORT)
cd "$(dirname "$0")/.." || exit 1

# Prints the version of a Java program, such as 21.0.7, or nothing if it does not work.
java_version() {
  "$1" -version 2>&1 | sed -n 's/.* version "\([0-9][^"]*\)".*/\1/p'
}

JAVA=
FOUND=
for candidate in "${JAVA_HOME:+$JAVA_HOME/bin/java}" java; do
  [ -n "$candidate" ] || continue
  version=$(java_version "$candidate" 2>/dev/null)
  [ -n "$version" ] || continue
  FOUND="$FOUND $version"
  major=${version%%[!0-9]*} # "1.8.0" gives 1
  if [ "$major" -ge 21 ]; then
    JAVA=$candidate
    break
  fi
done

if [ -z "$JAVA" ]; then
  echo "This app needs Java 21 or newer (a JDK)."
  if [ -n "$FOUND" ]; then
    echo "The Java found here is too old:$FOUND."
  else
    echo "No Java was found."
  fi
  echo "Get it from https://adoptium.net, open a new terminal and run this again."
  exit 1
fi
if ! "$JAVA" --list-modules | grep -q '^jdk.compiler'; then
  echo "The Java found here can only run programs. Building this app needs a JDK, version 21 or newer."
  echo "Get it from https://adoptium.net, open a new terminal and run this again."
  exit 1
fi

SERVER_PORT="${1:-${SERVER_PORT:-8080}}"
PUBLIC_BASE_URL="${PUBLIC_BASE_URL:-http://localhost:$SERVER_PORT}"
export SERVER_PORT PUBLIC_BASE_URL

"$JAVA" scripts/Prepare.java "$SERVER_PORT" || exit 1

echo "Starting. Wait for the line \"Started VolunteerDispatchApplication\", then open:"
echo
echo "    http://localhost:$SERVER_PORT"
echo
if [ -n "$DISPATCHER_PIN" ]; then
  echo "The dispatcher PIN is the one you set in DISPATCHER_PIN."
else
  echo "The dispatcher PIN is new at every start. Look for \"Dispatcher PIN for this run\" below."
fi
echo "To stop the app, press Ctrl+C."
echo

exec "$JAVA" -jar target/volunteer-dispatch-*.jar
