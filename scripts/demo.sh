#!/usr/bin/env bash
# Prepara a demonstração na cópia atual (main ou worktree):
#   1. derruba o backend desta cópia, zera o schema do banco dela e esvazia as filas do vhost dela;
#   2. sobe o backend de novo (Liquibase recria o schema e a carga de referência);
#   3. pela API, cria, publica e preenche de propostas uma compra por cenário de critério.
# As datas são relativas a hoje, para o prazo de propostas nunca estar vencido (PER-08).
set -euo pipefail

ROOT=$(git rev-parse --show-toplevel)
PG=compra-direta-desafio-postgres
MQ=compra-direta-desafio-rabbitmq
# shellcheck disable=SC1091
WT_SLUG=main BACKEND_PORT=8080 DB_NAME=compra_direta RABBIT_VHOST=/
[[ -f "$ROOT/.env.worktree" ]] && source "$ROOT/.env.worktree"
# Trava antes de qualquer coisa destrutiva (repete a do dev.sh de propósito): worktree ligada sem
# .env.worktree ficaria com os padrões acima, que são os da MAIN, e o DROP SCHEMA apagaria o banco dela.
GIT_DIR_ABS=$(realpath "$(git rev-parse --absolute-git-dir)")
GIT_COMUM_ABS=$(realpath "$(git rev-parse --path-format=absolute --git-common-dir)")
if [[ "$GIT_DIR_ABS" != "$GIT_COMUM_ABS" && ! -f "$ROOT/.env.worktree" ]]; then
    printf '\033[1;31m[demo]\033[0m %s\n' "$ROOT: esta worktree não foi criada pela skill worktree-nova: sem .env.worktree ela usaria o banco, o vhost e as portas da main. Crie a frente com 'scripts/dev.sh worktree-nova <slug>'." >&2
    exit 1
fi
API="http://localhost:$BACKEND_PORT/api"
JQ=(mise exec -- jq)

log() { printf '\033[1;35m[demo]\033[0m %s\n' "$*"; }

post() { # post <caminho> <json>  → corpo da resposta; falha se HTTP >= 400
    local resp codigo
    resp=$(curl -s -w '\n%{http_code}' -X POST "$API$1" -H 'Content-Type: application/json' -d "$2")
    codigo=${resp##*$'\n'}
    resp=${resp%$'\n'*}
    if (( codigo >= 400 )); then
        printf 'POST %s → %s\n%s\n' "$1" "$codigo" "$resp" >&2
        exit 1
    fi
    printf '%s' "$resp"
}

log "zerando o ambiente [$WT_SLUG]: banco $DB_NAME e filas do vhost $RABBIT_VHOST"
"$ROOT/scripts/dev.sh" derrubar >/dev/null
docker exec "$PG" psql -q -U compra_direta -d "$DB_NAME" \
    -c 'DROP SCHEMA public CASCADE; CREATE SCHEMA public;' >/dev/null
for fila in $(docker exec "$MQ" rabbitmqctl -q list_queues -p "$RABBIT_VHOST" name --no-table-headers 2>/dev/null); do
    docker exec "$MQ" rabbitmqctl -q purge_queue -p "$RABBIT_VHOST" "$fila" >/dev/null
done
"$ROOT/scripts/dev.sh" subir

HOJE=$(date +%F)
LIMITE=$(date -d '+30 days' +%F)

criar_e_publicar() { # criar_e_publicar <objeto> <modalidade> <criterio> <ids-json> → id
    local corpo id
    corpo=$("${JQ[@]}" -n --arg objeto "$1" --arg modalidade "$2" --arg criterio "$3" \
        --argjson fornecedores "$4" --arg abertura "$HOJE" --arg limite "$LIMITE" '{
            objeto: $objeto,
            justificativa: "Compra criada pela skill preparar-demo para demonstração",
            modalidade: $modalidade, criterioJulgamento: $criterio,
            unidadeCompradoraId: 1, categoriaCompraId: 1,
            dataAbertura: $abertura, dataLimitePropostas: $limite,
            itens: [{descricao: "Item de demonstração", unidadeMedida: "UN",
                     quantidade: 10, valorUnitarioEstimado: 100.00}],
            fornecedoresConvidadosIds: $fornecedores }')
    id=$(post /compras-diretas "$corpo" | "${JQ[@]}" -r .id)
    post "/compras-diretas/$id/publicar" '{}' >/dev/null
    echo "$id"
}

proposta() { # proposta <compraId> <fornecedorId> <valor|null> <desconto|null> <prazo>
    post "/compras-diretas/$1/propostas" \
        "{\"fornecedorId\":$2,\"valorProposto\":$3,\"percentualDesconto\":$4,\"prazoEntregaDias\":$5}" >/dev/null
}

log "cenário MENOR_PRECO"
MP=$(criar_e_publicar "DEMO MENOR_PRECO: resmas de papel A4" DISPENSA_DE_LICITACAO MENOR_PRECO '[1,2,3]')
proposta "$MP" 1 950.00 null 10
proposta "$MP" 2 870.50 null 12
proposta "$MP" 3 910.00 null 7

log "cenário MAIOR_DESCONTO"
MD=$(criar_e_publicar "DEMO MAIOR_DESCONTO: manutenção de ar-condicionado" DISPENSA_DE_LICITACAO MAIOR_DESCONTO '[4,5,6]')
proposta "$MD" 4 null 8.50 15
proposta "$MD" 5 null 12.00 20
proposta "$MD" 6 null 10.00 10

log "cenário NAO_SE_APLICA (inexigibilidade)"
NA=$(criar_e_publicar "DEMO NAO_SE_APLICA: suporte de equipamento exclusivo" INEXIGIBILIDADE NAO_SE_APLICA '[7]')
proposta "$NA" 7 null null 30

log "cenário de erro: publicada sem propostas"
SP=$(criar_e_publicar "DEMO SEM PROPOSTAS: apurar deve recusar" DISPENSA_DE_LICITACAO MENOR_PRECO '[1,2,3]')

cat <<EOF

Pronto. Compras publicadas, prontas para "Apurar Vencedor":
  id $MP  MENOR_PRECO     → deve vencer Beta Comércio (fornecedor 2, R\$ 870,50)
  id $MD  MAIOR_DESCONTO  → deve vencer Maria Oliveira (fornecedor 5, 12%)
  id $NA  NAO_SE_APLICA   → deve vencer Ana Costa (fornecedor 7, proposta única)
  id $SP  sem propostas   → apurar deve responder 422

API: $API/compras-diretas
EOF
