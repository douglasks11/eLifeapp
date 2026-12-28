#!/usr/bin/env bash
# Dá ou tira a permissão SYSTEM_ADMIN de uma conta que já entrou no elifee.
#   ./deploy/admin.sh <dev|prod> <email> [--remover]
set -euo pipefail

env="${1:-}"; email="${2:-}"; acao="${3:-}"
if [[ ! "$env" =~ ^(dev|prod)$ || -z "$email" || ( -n "$acao" && "$acao" != "--remover" ) ]]; then
  echo "Uso: $0 <dev|prod> <email> [--remover]" >&2; exit 2
fi
[[ "$acao" == "--remover" ]] && valor=false || valor=true

# O SQL vai pela entrada padrão: só assim o psql troca :'email' com as aspas certas.
sql() { docker exec -i "elifee-$env-postgres" psql -U elifee -d elifee -v ON_ERROR_STOP=1 -v email="$email" -v id="${id:-}" -v valor="$valor" "$@"; }

ids="$(sql -At <<<"SELECT id FROM usuario WHERE lower(email) = lower(:'email') AND excluido_em IS NULL;")"
if [[ -z "$ids" ]]; then
  echo "Nenhuma conta com esse e-mail. Entre uma vez no site com ela e tente de novo." >&2; exit 1
fi
sql <<<"SELECT u.nome, u.email, u.criado_em::timestamp(0) AS criada_em, u.ultimo_acesso::timestamp(0) AS ultimo_acesso, s.nome AS salao, u.sistema_admin
FROM usuario u LEFT JOIN membro m ON m.usuario_sub = u.usuario_sub LEFT JOIN salao s ON s.id = m.salao_id
WHERE lower(u.email) = lower(:'email') AND u.excluido_em IS NULL;"
if [[ "$(wc -l <<<"$ids")" -gt 1 ]]; then
  echo "Há mais de uma conta com esse e-mail: não dá para saber qual é a certa, nada foi mudado." >&2; exit 1
fi

[[ $valor == true ]] && pergunta="Dar acesso a TODOS os salões e contas para esta pessoa?" || pergunta="Tirar a permissão SYSTEM_ADMIN desta pessoa?"
read -rp "$pergunta [s/N] " r
[[ "$r" =~ ^[sS]$ ]] || { echo "Nada foi mudado."; exit 1; }
id="$ids"
sql -q <<<"UPDATE usuario SET sistema_admin = :valor WHERE id = :'id';"
echo "Pronto. Vale na próxima vez que a pessoa abrir o site."
