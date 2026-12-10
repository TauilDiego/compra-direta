#!/usr/bin/env bash
# Ambiente de desenvolvimento do Compra Direta, para a main ou para qualquer worktree.
#
#   scripts/dev.sh subir [--sem-frontend]      sobe infra + backend (+ frontend) desta cópia
#   scripts/dev.sh derrubar [--infra]          derruba backend/frontend desta cópia (e a infra)
#   scripts/dev.sh status                      mostra portas, banco e vhost de cada cópia
#   scripts/dev.sh worktree-nova <slug>        cria branch feat/<slug> + worktree isolada
#   scripts/dev.sh worktree-encerrar <slug> [--forcar]
#   scripts/dev.sh hooks                       ativa os hooks versionados em .githooks/ (vale para todas as cópias)
#
# Isolamento: uma infra só (docker compose), mas cada worktree tem database, vhost e portas
# próprios, definidos no .env.worktree da raiz dela. A main não tem .env.worktree (slot 0).
# Worktree ligada sem .env.worktree (criada fora do worktree-nova) é recusada por subir e
# derrubar: sem o arquivo ela usaria o banco, o vhost e as portas da main.
set -euo pipefail

ROOT=$(git rev-parse --show-toplevel)
MAIN=$(git worktree list --porcelain | awk '/^worktree /{print $2; exit}')
WT_BASE="$(dirname "$MAIN")/$(basename "$MAIN")-wt"
PG=compra-direta-desafio-postgres
MQ=compra-direta-desafio-rabbitmq
DB_USER=compra_direta

log() { printf '\033[1;34m[dev]\033[0m %s\n' "$*"; }
erro() { printf '\033[1;31m[dev]\033[0m %s\n' "$*" >&2; exit 1; }

# Worktree ligada (git worktree add) tem git-dir próprio, diferente do git-common-dir da main.
eh_worktree_ligada() { # eh_worktree_ligada <raiz>
    local dir comum
    dir=$(realpath "$(git -C "$1" rev-parse --absolute-git-dir)") || erro "não consegui ler o git-dir de $1"
    comum=$(realpath "$(git -C "$1" rev-parse --path-format=absolute --git-common-dir)") \
        || erro "não consegui ler o git-common-dir de $1"
    [[ "$dir" != "$comum" ]]
}

exigir_env_worktree() { # exigir_env_worktree <raiz>
    if eh_worktree_ligada "$1" && [[ ! -f "$1/.env.worktree" ]]; then
        erro "$1: esta worktree não foi criada pela skill worktree-nova: sem .env.worktree ela usaria o banco, o vhost e as portas da main. Crie a frente com 'scripts/dev.sh worktree-nova <slug>'."
    fi
}

carregar_env() { # sem argumento = cópia atual, que precisa ser a main ou uma worktree do worktree-nova
    (( $# )) || exigir_env_worktree "$ROOT"
    local raiz=${1:-$ROOT}
    WT_SLUG=main WT_SLOT=0 BACKEND_PORT=8080 FRONTEND_PORT=8081 DB_NAME=compra_direta RABBIT_VHOST=/
    if [[ -f "$raiz/.env.worktree" ]]; then
        # shellcheck disable=SC1091
        source "$raiz/.env.worktree"
    fi
}

porta_em_uso() { ss -ltnH "sport = :$1" | grep -q .; }

esperar() { # esperar <segundos> <descricao> <comando...>
    local limite=$1 desc=$2; shift 2
    local fim=$((SECONDS + limite))
    until "$@" >/dev/null 2>&1; do
        (( SECONDS < fim )) || return 1
        sleep 2
    done
    log "$desc ok"
}

infra_subir() {
    if [[ "$(docker inspect -f '{{.State.Running}}' "$PG" 2>/dev/null)" != true ]] \
        || [[ "$(docker inspect -f '{{.State.Running}}' "$MQ" 2>/dev/null)" != true ]]; then
        log "subindo infra (docker compose da main)"
        docker compose -f "$MAIN/docker-compose.yml" up -d
    fi
    esperar 60 "postgres" docker exec "$PG" pg_isready -U "$DB_USER" || erro "postgres não respondeu"
    esperar 90 "rabbitmq" docker exec "$MQ" rabbitmq-diagnostics -q check_running || erro "rabbitmq não respondeu"
}

garantir_db_e_vhost() {
    [[ "$WT_SLUG" == main ]] && return 0
    if ! docker exec "$PG" psql -U "$DB_USER" -d postgres -tAc \
        "SELECT 1 FROM pg_database WHERE datname='$DB_NAME'" | grep -q 1; then
        docker exec "$PG" createdb -U "$DB_USER" "$DB_NAME"
        log "database $DB_NAME criado"
    fi
    if ! docker exec "$MQ" rabbitmqctl -q list_vhosts | grep -qx "$RABBIT_VHOST"; then
        docker exec "$MQ" rabbitmqctl -q add_vhost "$RABBIT_VHOST"
        docker exec "$MQ" rabbitmqctl -q set_permissions -p "$RABBIT_VHOST" guest '.*' '.*' '.*'
        log "vhost $RABBIT_VHOST criado"
    fi
}

iniciar_em_background() { # iniciar_em_background <log> <dir> <comando...>
    # setsid + nohup: sem isso o processo morre junto com o shell que o chamou.
    # O redirecionamento fica no subshell INTEIRO e o comando roda com exec: se só o comando
    # final for redirecionado, o bash intermediário segura o stdout de quem chamou o script
    # (ex.: um pipe para tail) e quem chamou nunca recebe EOF (o comando "trava").
    local arquivo=$1 dir=$2; shift 2
    (cd "$dir" && exec setsid nohup "$@") </dev/null >"$arquivo" 2>&1 &
    disown
}

matar_porta() {
    local porta=$1 pids
    pids=$(lsof -tiTCP:"$porta" -sTCP:LISTEN 2>/dev/null || true)
    [[ -z "$pids" ]] && return 0
    # shellcheck disable=SC2086
    kill $pids 2>/dev/null || true
    for _ in $(seq 1 15); do porta_em_uso "$porta" || { log "porta $porta liberada"; return 0; }; sleep 1; done
    # shellcheck disable=SC2086
    kill -9 $pids 2>/dev/null || true
    log "porta $porta liberada (kill -9)"
}

cmd_subir() {
    local com_frontend=1
    [[ "${1:-}" == --sem-frontend ]] && com_frontend=0
    carregar_env
    mkdir -p "$ROOT/.run"
    infra_subir
    garantir_db_e_vhost

    porta_em_uso "$BACKEND_PORT" && erro "porta $BACKEND_PORT ocupada. Rode 'scripts/dev.sh status'"
    log "backend [$WT_SLUG] em :$BACKEND_PORT (db=$DB_NAME vhost=$RABBIT_VHOST), log em .run/backend.log"
    iniciar_em_background "$ROOT/.run/backend.log" "$ROOT/backend" env \
        SERVER_PORT="$BACKEND_PORT" \
        SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/$DB_NAME" \
        SPRING_RABBITMQ_VIRTUAL_HOST="$RABBIT_VHOST" \
        mise exec -- mvn -q -B spring-boot:run
    esperar 180 "backend :$BACKEND_PORT" curl -sf "http://localhost:$BACKEND_PORT/v3/api-docs" \
        || { tail -n 40 "$ROOT/.run/backend.log"; erro "backend não subiu (log acima)"; }

    (( com_frontend )) || return 0
    porta_em_uso "$FRONTEND_PORT" && erro "porta $FRONTEND_PORT ocupada. Rode 'scripts/dev.sh status'"
    if [[ ! -d "$ROOT/frontend/node_modules" ]]; then
        log "instalando dependências do frontend (npm ci)"
        (cd "$ROOT/frontend" && mise exec -- npm ci --no-audit --no-fund)
    fi
    log "frontend [$WT_SLUG] em :$FRONTEND_PORT, log em .run/frontend.log"
    iniciar_em_background "$ROOT/.run/frontend.log" "$ROOT/frontend" env \
        VUE_APP_API_URL="http://localhost:$BACKEND_PORT/api" \
        mise exec -- npm run serve -- --port "$FRONTEND_PORT"
    esperar 180 "frontend :$FRONTEND_PORT" curl -sf "http://localhost:$FRONTEND_PORT/" \
        || { tail -n 40 "$ROOT/.run/frontend.log"; erro "frontend não subiu (log acima)"; }
}

cmd_derrubar() {
    carregar_env
    log "derrubando backend/frontend [$WT_SLUG]"
    matar_porta "$BACKEND_PORT"
    matar_porta "$FRONTEND_PORT"
    if [[ "${1:-}" == --infra ]]; then
        log "parando a infra: afeta TODAS as cópias (main e worktrees)"
        docker compose -f "$MAIN/docker-compose.yml" stop
    fi
}

cmd_status() {
    local raiz
    while read -r raiz; do
        carregar_env "$raiz"
        local b=parado f=parado
        porta_em_uso "$BACKEND_PORT" && b=rodando
        porta_em_uso "$FRONTEND_PORT" && f=rodando
        printf '%-28s slot=%s backend:%s(%s) frontend:%s(%s) db=%s vhost=%s\n' \
            "$WT_SLUG [$(git -C "$raiz" branch --show-current)]" "$WT_SLOT" \
            "$BACKEND_PORT" "$b" "$FRONTEND_PORT" "$f" "$DB_NAME" "$RABBIT_VHOST"
    done < <(git worktree list --porcelain | awk '/^worktree /{print $2}')
}

proximo_slot() {
    local usados n=1
    usados=$(cat "$WT_BASE"/*/.env.worktree 2>/dev/null | sed -n 's/^WT_SLOT=//p' || true)
    while grep -qx "$n" <<<"$usados"; do n=$((n + 1)); done
    echo "$n"
}

cmd_worktree_nova() {
    local slug=${1:-}
    [[ "$slug" =~ ^[a-z0-9]+(-[a-z0-9]+)*$ ]] || erro "slug inválido: use kebab-case, ex.: convite-por-email"
    local dir="$WT_BASE/$slug" branch="feat/$slug"
    [[ -e "$dir" ]] && erro "$dir já existe"
    git -C "$MAIN" show-ref --verify --quiet "refs/heads/$branch" && erro "branch $branch já existe"

    local slot; slot=$(proximo_slot)
    log "criando $branch em $dir a partir da main (slot $slot)"
    mkdir -p "$WT_BASE"
    git -C "$MAIN" worktree add -b "$branch" "$dir" main

    cat >"$dir/.env.worktree" <<EOF
# Gerado por scripts/dev.sh worktree-nova. Fora do git.
WT_SLUG=$slug
WT_SLOT=$slot
BACKEND_PORT=$((8080 + 10 * slot))
FRONTEND_PORT=$((8081 + 10 * slot))
DB_NAME=compra_direta_${slug//-/_}
RABBIT_VHOST=compra-direta-$slug
EOF
    mise trust -q "$dir/mise.toml"
    carregar_env "$dir"
    infra_subir
    garantir_db_e_vhost
    log "rodando os testes na worktree nova para validar"
    (cd "$dir/backend" && mise exec -- mvn -q -B test) || erro "testes falharam na worktree nova"
    log "pronto: cd $dir && scripts/dev.sh subir"
    log "backend :$BACKEND_PORT | frontend :$FRONTEND_PORT | db $DB_NAME | vhost $RABBIT_VHOST"
}

cmd_worktree_encerrar() {
    local slug=${1:-} forcar=${2:-}
    [[ -n "$slug" ]] || erro "informe o slug"
    local dir="$WT_BASE/$slug" branch="feat/$slug"
    [[ -f "$dir/.env.worktree" ]] || erro "$dir não é uma worktree criada por este script"
    if [[ -n "$(git -C "$dir" status --porcelain)" && "$forcar" != --forcar ]]; then
        git -C "$dir" status --short
        erro "há alterações não commitadas em $dir (acima). Commite ou use --forcar"
    fi
    carregar_env "$dir"
    matar_porta "$BACKEND_PORT"
    matar_porta "$FRONTEND_PORT"
    infra_subir
    docker exec "$PG" dropdb -U "$DB_USER" --if-exists "$DB_NAME" && log "database $DB_NAME removido"
    docker exec "$MQ" rabbitmqctl -q delete_vhost "$RABBIT_VHOST" 2>/dev/null && log "vhost $RABBIT_VHOST removido" || true
    git -C "$MAIN" worktree remove ${forcar:+--force} "$dir"
    log "worktree removida"
    if git -C "$MAIN" branch -d "$branch" 2>/dev/null; then
        log "branch $branch apagada (já estava mergeada)"
    else
        log "branch $branch MANTIDA: não está mergeada na main"
    fi
}

cmd_hooks() {
    git -C "$MAIN" config core.hooksPath .githooks
    log "hooks ativos (core.hooksPath=.githooks): pre-commit (testes), commit-msg (FT-05), pre-push (revisão adversarial)"
}

case "${1:-}" in
    subir) shift; cmd_subir "$@" ;;
    derrubar) shift; cmd_derrubar "$@" ;;
    status) cmd_status ;;
    worktree-nova) shift; cmd_worktree_nova "$@" ;;
    worktree-encerrar) shift; cmd_worktree_encerrar "$@" ;;
    hooks) cmd_hooks ;;
    *) sed -n '2,11p' "$0"; exit 1 ;;
esac
