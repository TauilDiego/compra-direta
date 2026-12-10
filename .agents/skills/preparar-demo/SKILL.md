---
name: preparar-demo
description: Zera o banco e as filas da cópia atual (main ou worktree) e cria pela API, com datas relativas a hoje, compras publicadas com propostas nos 3 cenários de critério de julgamento (MENOR_PRECO, MAIOR_DESCONTO, NAO_SE_APLICA) mais uma sem propostas, prontas para apurar o vencedor. Use quando pedirem para preparar a demo ou a apresentação, gerar dados de exemplo ou resetar o ambiente.
---

# preparar-demo

```bash
scripts/demo.sh
```

**Destrutivo para a cópia atual:** apaga todos os dados do banco dela (`DROP SCHEMA public
CASCADE`) e esvazia as filas do vhost dela. Avise o dono antes de rodar na main (FT-09). Em
worktree só afeta o banco e o vhost da própria worktree. Worktree sem `.env.worktree` (criada fora
da skill `worktree-nova`) é recusada antes de qualquer passo destrutivo: sem o arquivo, o script
zeraria o banco da main.

O que acontece:
1. Derruba o backend da cópia, zera o schema e purga as filas do vhost.
2. `scripts/dev.sh subir`: o Liquibase recria o schema e a carga de referência (unidades,
   categorias, fornecedores e as 2 compras antigas em RASCUNHO).
3. Pela API (o mesmo caminho que o usuário usa), cria e **publica** uma compra por cenário e
   registra as propostas:

| Cenário | Convidados | Propostas | Vencedor esperado |
|---|---|---|---|
| MENOR_PRECO | 1, 2, 3 | R$ 950,00 · R$ 870,50 · R$ 910,00 | fornecedor 2 (Beta) |
| MAIOR_DESCONTO | 4, 5, 6 | 8,5% · 12% · 10% | fornecedor 5 (Maria Oliveira) |
| NAO_SE_APLICA | 7 | proposta única, sem valor | fornecedor 7 (Ana Costa) |
| sem propostas | 1, 2, 3 | nenhuma | apurar responde 422 |

O script imprime os ids criados. Relate-os ao dono.

## Por que pela API e não por changeset

A data limite de propostas precisa estar no futuro no momento da demo. Um changeset com data fixa
vence, como aconteceu com a carga original (PER-08). Pela API, a publicação também dispara o fluxo
real de notificação via RabbitMQ.

## Armadilhas

- **Filas sem purgar depois de zerar o banco:** os ids recomeçam do 1, e uma mensagem velha de
  "compra 3 publicada" criaria notificações para a compra 3 nova, que é outra. Por isso o script
  purga as filas do vhost antes de subir.
- `jq` vem do `mise.toml` (`mise exec -- jq`), não do sistema (FT-07).
