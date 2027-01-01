#!/bin/sh
# Maven Wrapper start script for macOS and Linux. Needs only Java 21 or newer.
cd "$(dirname "$0")" || exit 1

if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
  JAVA="$JAVA_HOME/bin/java"
else
  JAVA=java
fi

exec "$JAVA" -Dfile.encoding=UTF-8 "-Dmaven.multiModuleProjectDirectory=$(pwd)" \
  -classpath .mvn/wrapper/maven-wrapper.jar \
  org.apache.maven.wrapper.MavenWrapperMain "$@"
