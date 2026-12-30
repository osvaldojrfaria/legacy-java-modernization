#!/usr/bin/env bash
# Builds both applications: the legacy one with its Java 8, the modern one with Java 25.
set -euo pipefail
cd "$(dirname "$0")/.."
JAVA_HOME=${JAVA8_HOME:-/usr/lib/jvm/java-8-openjdk-amd64} mvn -B -q -f legacy/pom.xml package "$@"
mvn -B -q -f app/pom.xml package "$@"
