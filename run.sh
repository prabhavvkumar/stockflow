#!/bin/bash
# Starts the backend with Java 17 on http://localhost:8090. Press Ctrl+C to stop it.
set -euo pipefail
cd "$(dirname "$0")/backend"

export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
exec mvn spring-boot:run
