#!/usr/bin/env bash
set -euo pipefail
PORT="${1:-8080}"
java -cp build/owasp-demo.jar com.krugle.owaspdemo.App "$PORT"
