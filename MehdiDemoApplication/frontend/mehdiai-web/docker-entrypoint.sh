#!/bin/sh
set -eu

: "${API_BASE_URL:=}"
: "${LOGIN_ENDPOINT:=/api/auth/login}"
: "${REGISTER_ENDPOINT:=/api/auth/register}"

envsubst < /usr/share/nginx/html/config.template.js > /usr/share/nginx/html/config.js

exec "$@"
