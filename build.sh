#!/bin/sh
# Build helper for netsi: picks a JDK and delegates all arguments to the Gradle
# wrapper. Usage: ./build.sh assembleDebug   (or any other Gradle task)
#
# JDK resolution order:
#   1. JAVA_HOME from the environment (if it points to a valid JDK)
#   2. JetBrains Runtime bundled with Android Studio (macOS default install)
#   3. java from PATH (gradlew finds it itself when JAVA_HOME is unset)
set -e

if [ -z "$JAVA_HOME" ] || [ ! -x "$JAVA_HOME/bin/java" ]; then
    AS_JBR="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
    if [ -x "$AS_JBR/bin/java" ]; then
        JAVA_HOME="$AS_JBR"
        export JAVA_HOME
    else
        unset JAVA_HOME
    fi
fi

exec ./gradlew "$@"
