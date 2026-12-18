#!/usr/bin/env bash
# Usage :  source scripts/token.sh ;  TOKEN=$(token customer-1)
token() {
  curl -s -d "client_id=ebank-angular" -d "grant_type=password" \
       -d "username=$1" -d "password=${2:-1234}" \
       http://localhost:8080/realms/ebank/protocol/openid-connect/token \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['access_token'])"
}
