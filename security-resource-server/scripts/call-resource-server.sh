#!/usr/bin/env bash
# Calls the local resource server with an access token issued by the local authorization server.
#
# Usage, from the repository root:
#   export ACCESS_TOKEN_FILE=$(mktemp)
#   ./security-authorization-server/scripts/authorization-code-flow.sh projects:read
#   ./security-resource-server/scripts/call-resource-server.sh
#
# Environment overrides: RESOURCE_SERVER
set -euo pipefail

RESOURCE_SERVER=${RESOURCE_SERVER:-http://localhost:8081}
: "${ACCESS_TOKEN_FILE:?Set ACCESS_TOKEN_FILE to the file written by authorization-code-flow.sh}"

for command in curl jq; do
  command -v "$command" >/dev/null || {
    echo "$command is required" >&2
    exit 1
  }
done

ACCESS_TOKEN=$(cat "$ACCESS_TOKEN_FILE")
WORK_DIR=$(mktemp -d)
trap 'rm -rf "$WORK_DIR"' EXIT

# call METHOD PATH [TOKEN [LABEL]]: prints the status, the Bearer challenge if any, and the body.
call() {
  local method=$1 path=$2 token=${3-} label=${4-access token}
  local auth=()
  if [ -n "$token" ]; then
    # Read the header from a file so the token does not show up in the process list.
    printf 'Authorization: Bearer %s\n' "$token" >|"$WORK_DIR/auth-header"
    auth=(-H "@$WORK_DIR/auth-header")
  fi
  echo
  if [ -n "$token" ]; then
    echo "== $method $path ($label)"
  else
    echo "== $method $path (no token)"
  fi
  local status
  status=$(curl -s -X "$method" ${auth[@]+"${auth[@]}"} -D "$WORK_DIR/headers" -o "$WORK_DIR/body" \
    -w '%{http_code}' "$RESOURCE_SERVER$path")
  echo "status: $status"
  grep -i '^www-authenticate:' "$WORK_DIR/headers" | tr -d '\r' || true
  if [ -s "$WORK_DIR/body" ]; then
    jq . "$WORK_DIR/body" 2>/dev/null || cat "$WORK_DIR/body"
  fi
}

# Changes the first signature character, which always alters the decoded signature bytes.
tampered_token() {
  local signature=${ACCESS_TOKEN##*.}
  local replacement=A
  [ "${signature:0:1}" = A ] && replacement=B
  printf '%s.%s%s' "${ACCESS_TOKEN%.*}" "$replacement" "${signature:1}"
}

call GET /api/me "$ACCESS_TOKEN"
call GET /api/projects "$ACCESS_TOKEN"
call GET /api/projects/project-alpha "$ACCESS_TOKEN"
call GET /api/projects/project-unknown "$ACCESS_TOKEN"
call POST /api/projects "$ACCESS_TOKEN"
call GET /api/me
call GET /api/me "$(tampered_token)" "tampered signature"
