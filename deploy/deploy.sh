#!/usr/bin/env bash
# Builda e sobe o elifee. Uso: ./deploy/deploy.sh <dev|prod>
set -euo pipefail

amb="${1:-}"
[[ "$amb" == dev || "$amb" == prod ]] || { echo "uso: $0 <dev|prod>" >&2; exit 2; }
aqui="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
stack="${ELIFEE_STACK_DIR:-/opt/stacks/elifee-$amb}"
env_file="$stack/.env"
[[ -f "$env_file" ]] || { echo "falta $env_file (modelo: deploy/.env.example)" >&2; exit 1; }
grep -qx "DEPLOY_ENV=$amb" "$env_file" || { echo "DEPLOY_ENV em $env_file não é $amb" >&2; exit 1; }

dc() { docker compose --env-file "$env_file" -f "$aqui/docker-compose.yml" "$@"; }
dc config -q

pg="elifee-$amb-postgres"
if [[ "$(docker inspect -f '{{.State.Running}}' "$pg" 2>/dev/null)" == true ]]; then
  mkdir -p "$stack/backups"
  dump="$stack/backups/antes-do-deploy-$(date +%Y%m%d-%H%M%S).dump"
  echo "> backup em $dump"
  (umask 077; docker exec "$pg" pg_dump -U elifee -Fc elifee > "$dump")
fi

echo "> build"
dc build
echo "> subindo"
if ! dc up -d --wait --wait-timeout 180; then
  echo "não ficou saudável. Últimas linhas da API:" >&2
  dc logs --tail 60 api >&2
  exit 1
fi
dc ps

# Mesmo caminho do túnel: Traefik da infra, escolhendo pelo Host.
valor() { grep -E "^$1=" "$env_file" | tail -1 | cut -d= -f2-; }
traefik="${ELIFEE_TRAEFIK:-http://127.0.0.1:8081}"
espera() { # host caminho código-esperado
  local cod=""
  for _ in 1 2 3 4 5 6 7 8 9 10; do
    cod="$(curl -s -o /dev/null -w '%{http_code}' --max-time 10 -H "Host: $1" "$traefik$2" || true)"
    [[ "$cod" == "$3" ]] && { echo "  ok $1$2 ($cod)"; return 0; }
    sleep 2
  done
  echo "  FALHOU $1$2: veio $cod, esperado $3" >&2
  return 1
}
echo "> conferindo pelo Traefik"
espera "$(valor WEB_HOST)" / 200
espera "$(valor API_HOST)" /v1/me 401
espera "$(valor API_HOST)" /q/health 403
echo "Pronto: https://$(valor WEB_HOST)"
