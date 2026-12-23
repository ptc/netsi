#!/bin/sh
# Build-Helper fuer netsi: setzt JAVA_HOME auf das mit Android Studio
# mitgelieferte JBR (JDK 21) und reicht alle Argumente an den Gradle Wrapper durch.
# Aufruf: ./build.sh assembleDebug   (oder beliebige Gradle-Tasks)
set -e
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export JAVA_HOME
exec ./gradlew "$@"
