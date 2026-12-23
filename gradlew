#!/bin/sh
#
# Gradle Wrapper 启动脚本（POSIX / macOS / Linux / Git Bash）
#
# 只做三件事：定位 java、把 gradle-wrapper.jar 放进 classpath、把参数原样转交。
# 依赖解析和发行版下载由 org.gradle.wrapper.GradleWrapperMain 负责。

set -e

APP_HOME=$(cd -P "$(dirname "$0")" > /dev/null 2>&1 && pwd -P)

if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
elif command -v java > /dev/null 2>&1; then
    JAVACMD=java
else
    echo "ERROR: JAVA_HOME 未设置，且 PATH 里找不到 java。" >&2
    echo "       请安装 JDK 17+ 并设置 JAVA_HOME。" >&2
    exit 1
fi

WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
if [ ! -f "$WRAPPER_JAR" ]; then
    echo "ERROR: 缺少 $WRAPPER_JAR" >&2
    exit 1
fi

# 未加引号的 $GRADLE_OPTS 是刻意的：它可能包含多个以空格分隔的 JVM 参数。
exec "$JAVACMD" $GRADLE_OPTS \
    "-Dorg.gradle.appname=gradlew" \
    -classpath "$WRAPPER_JAR" \
    org.gradle.wrapper.GradleWrapperMain "$@"
