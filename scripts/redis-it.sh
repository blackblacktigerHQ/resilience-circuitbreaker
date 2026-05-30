#!/usr/bin/env bash
set -euo pipefail

CONTAINER_NAME="${REDIS_IT_CONTAINER_NAME:-resilience-circuitbreaker-redis-it}"
IMAGE="${REDIS_IT_IMAGE:-redis:7-alpine}"
HOST_PORT="${REDIS_IT_PORT:-6380}"

start() {
  if docker ps --format '{{.Names}}' | grep -qx "$CONTAINER_NAME"; then
    echo "Redis IT container already running: $CONTAINER_NAME (127.0.0.1:${HOST_PORT})"
    return 0
  fi

  docker rm -f "$CONTAINER_NAME" >/dev/null 2>&1 || true
  docker run -d --name "$CONTAINER_NAME" -p "${HOST_PORT}:6379" "$IMAGE" >/dev/null

  for _ in $(seq 1 60); do
    if nc -z 127.0.0.1 "$HOST_PORT" 2>/dev/null \
        && docker exec "$CONTAINER_NAME" redis-cli ping 2>/dev/null | grep -qx PONG; then
      echo "Redis IT ready on 127.0.0.1:${HOST_PORT}"
      return 0
    fi
    sleep 0.2
  done

  echo "Redis IT failed to start" >&2
  docker logs "$CONTAINER_NAME" >&2 || true
  docker rm -f "$CONTAINER_NAME" >/dev/null 2>&1 || true
  exit 1
}

stop() {
  docker rm -f "$CONTAINER_NAME" >/dev/null 2>&1 || true
}

case "${1:-}" in
  start) start ;;
  stop) stop ;;
  *)
    echo "Usage: $0 {start|stop}" >&2
    exit 1
    ;;
esac
