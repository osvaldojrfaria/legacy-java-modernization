#!/usr/bin/env bash
# contract/run.sh legacy|app [maven options]: runs the contract against one of the applications.
set -euo pipefail
cd "$(dirname "$0")"
java=java
[ "$1" = legacy ] && java=${JAVA8_HOME:-/usr/lib/jvm/java-8-openjdk-amd64}/bin/java
exec mvn -B -q test -Dtarget="$1" -Dtarget.java="$java" "${@:2}"
