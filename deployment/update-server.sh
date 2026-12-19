#!/usr/bin/env bash
set -euo pipefail

BACKEND_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
FRUGO_ROOT="$(dirname "$BACKEND_DIR")"
FRONTEND_DIR="$FRUGO_ROOT/frugo-backoffice-FE"

if [[ ! -d "$FRONTEND_DIR/.git" ]]; then
  echo "Frontend repository not found at: $FRONTEND_DIR" >&2
  echo "Clone frugo-backoffice-FE next to frugo-BE first." >&2
  exit 1
fi

if [[ -n "$(git -C "$BACKEND_DIR" status --porcelain)" ]]; then
  echo "Backend checkout has local changes; commit or clean them before updating." >&2
  exit 1
fi

if [[ -n "$(git -C "$FRONTEND_DIR" status --porcelain)" ]]; then
  echo "Frontend checkout has local changes; commit or clean them before updating." >&2
  exit 1
fi

git -C "$BACKEND_DIR" pull --ff-only
git -C "$FRONTEND_DIR" pull --ff-only
cd "$BACKEND_DIR"
sudo docker compose -f compose.server.yaml up -d --build
