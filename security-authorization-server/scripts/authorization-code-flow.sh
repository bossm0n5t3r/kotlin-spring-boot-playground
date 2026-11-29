#!/usr/bin/env bash
# Plays the public client in an Authorization Code + PKCE flow against the local authorization server.
#
# Usage: ./authorization-code-flow.sh [scope ...]
#   scope defaults to projects:read, e.g. ./authorization-code-flow.sh projects:read projects:delete
#
# Environment overrides: ISSUER, CLIENT_ID, REDIRECT_URI
# Set ACCESS_TOKEN_FILE to also save the raw access token there (mode 600) for other scripts,
# e.g. export ACCESS_TOKEN_FILE=$(mktemp)
set -euo pipefail

ISSUER=${ISSUER:-http://localhost:9001}
CLIENT_ID=${CLIENT_ID:-playground-rest-client}
REDIRECT_URI=${REDIRECT_URI:-http://127.0.0.1:8080/callback}
SCOPE=${*:-projects:read}

for command in openssl curl jq; do
  command -v "$command" >/dev/null || {
    echo "$command is required" >&2
    exit 1
  }
done

b64url() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }
uri_encode() { jq -rn --arg value "$1" '$value | @uri'; }
query_param() { printf '%s' "$1" | sed -n "s/.*[?&]$2=\([^&#]*\).*/\1/p"; }

echo "== 1. PKCE and state"
CODE_VERIFIER=$(openssl rand 32 | b64url)
CODE_CHALLENGE=$(printf '%s' "$CODE_VERIFIER" | openssl dgst -sha256 -binary | b64url)
STATE=$(openssl rand 16 | b64url)
echo "code_verifier:  $CODE_VERIFIER"
echo "code_challenge: $CODE_CHALLENGE"
echo "state:          $STATE"

AUTHORIZATION_URL="$ISSUER/oauth2/authorize?response_type=code\
&client_id=$(uri_encode "$CLIENT_ID")\
&redirect_uri=$(uri_encode "$REDIRECT_URI")\
&scope=$(uri_encode "$SCOPE")\
&state=$STATE&code_challenge=$CODE_CHALLENGE&code_challenge_method=S256"

echo
echo "== 2. Sign in and consent in the browser"
echo "$AUTHORIZATION_URL"
if command -v open >/dev/null; then
  open "$AUTHORIZATION_URL"
elif command -v xdg-open >/dev/null; then
  xdg-open "$AUTHORIZATION_URL" >/dev/null 2>&1
fi
echo
echo "The browser ends at $REDIRECT_URI?code=... (a connection error there is expected)."
read -r -p "Paste the redirected URL: " REDIRECTED_URL

echo
echo "== 3. Check state"
ERROR=$(query_param "$REDIRECTED_URL" error)
if [ -n "$ERROR" ]; then
  echo "Authorization failed: error=$ERROR" >&2
  exit 1
fi
if [ "$(query_param "$REDIRECTED_URL" state)" != "$STATE" ]; then
  echo "state mismatch: discard the response" >&2
  exit 1
fi
echo "state matches"
CODE=$(query_param "$REDIRECTED_URL" code)
[ -n "$CODE" ] || {
  echo "No code in the redirected URL" >&2
  exit 1
}

request_token() {
  curl -s "$ISSUER/oauth2/token" \
    -d grant_type=authorization_code \
    --data-urlencode "code=$CODE" \
    --data-urlencode "redirect_uri=$REDIRECT_URI" \
    --data-urlencode "client_id=$CLIENT_ID" \
    --data-urlencode "code_verifier=$CODE_VERIFIER"
}

echo
echo "== 4. Exchange the code"
TOKEN_RESPONSE=$(request_token)
ACCESS_TOKEN=$(printf '%s' "$TOKEN_RESPONSE" | jq -r '.access_token // empty')
if [ -z "$ACCESS_TOKEN" ]; then
  echo "Token request failed: $TOKEN_RESPONSE" >&2
  exit 1
fi
printf '%s' "$TOKEN_RESPONSE" | jq '.access_token = "<jwt>"'
if [ -n "${ACCESS_TOKEN_FILE:-}" ]; then
  # umask only applies to new files, so restrict an existing file before writing the token.
  (umask 077 && : >|"$ACCESS_TOKEN_FILE" && chmod 600 "$ACCESS_TOKEN_FILE" &&
    printf '%s' "$ACCESS_TOKEN" >|"$ACCESS_TOKEN_FILE")
  echo "access token saved to $ACCESS_TOKEN_FILE"
fi

echo
echo "== 5. Decode the access token"
# JWT segments are base64url, which jq's @base64d does not accept as is.
printf '%s' "$ACCESS_TOKEN" | jq -R 'split(".") | .[0,1] | gsub("-"; "+") | gsub("_"; "/") | @base64d | fromjson'
TOKEN_KID=$(printf '%s' "$ACCESS_TOKEN" | jq -rR 'split(".") | .[0] | gsub("-"; "+") | gsub("_"; "/") | @base64d | fromjson | .kid')
if curl -s "$ISSUER/oauth2/jwks" | jq -e --arg kid "$TOKEN_KID" 'any(.keys[]; .kid == $kid)' >/dev/null; then
  echo "kid $TOKEN_KID is published in /oauth2/jwks"
else
  echo "kid $TOKEN_KID is not in /oauth2/jwks" >&2
  exit 1
fi

echo
echo "== 6. Reuse the code"
request_token | jq -c .
