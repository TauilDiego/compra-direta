---
name: derrubar-ambiente
description: Derruba o backend e o frontend da cópia atual do repo (main ou worktree) pela porta deles, sem afetar outras worktrees; com --infra também para Postgres e RabbitMQ. Use quando pedirem para parar, derrubar, matar ou encerrar o app, o backend ou o frontend.
---

# derrubar-ambiente

```bash
scripts/dev.sh derrubar           # backend + frontend desta cópia
scripts/dev.sh derrubar --infra   # e também para os containers (afeta TODAS as cópias)
```

Os processos são encerrados **pela porta** da cópia (`lsof -tiTCP:<porta> -sTCP:LISTEN`), com
`kill` e, se não liberarem em 15 s, `kill -9`. Confirme com `scripts/dev.sh status`. Numa worktree
sem `.env.worktree` (criada fora da skill `worktree-nova`) o script recusa rodar, para não matar
os processos da main.

## Armadilhas

- **NÃO use `pkill java`, `pkill node` ou `pkill -f spring-boot`.** Derruba o backend de todas as
  worktrees. E `pkill -f <padrão>`/`pgrep -f <padrão>` casa com a linha de comando do próprio
  shell que roda o comando (ele carrega o padrão no argv), então mata o processo errado ou lista
  ele mesmo. Por isso o script mata pela porta.
- **`--infra` derruba a infra de todo mundo.** Só use se nenhuma outra worktree estiver rodando
  (`status` mostra).
- Os dados ficam nos containers: `stop` preserva, `docker compose down` apaga. Para zerar
  dados de demonstração, use a skill `preparar-demo`, não `down`.
