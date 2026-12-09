---
name: worktree-encerrar
description: Fecha uma frente aberta com worktree-nova, derrubando os processos dela, apagando o database e o vhost RabbitMQ dela e removendo a worktree; a branch só é apagada se já estiver mergeada na main. Use quando pedirem para encerrar, fechar, limpar ou remover uma worktree ou frente de trabalho.
---

# worktree-encerrar

```bash
scripts/dev.sh status                           # confira o slug e se está rodando
scripts/dev.sh worktree-encerrar <slug>         # recusa se houver alteração não commitada
scripts/dev.sh worktree-encerrar <slug> --forcar  # descarta alterações: só com OK do dono
```

Ordem: derruba backend/frontend pela porta da worktree → `dropdb` do banco dela →
`delete_vhost` do vhost dela → `git worktree remove` → `git branch -d feat/<slug>`.

## Regras

- **Alteração não commitada → pare e pergunte.** O script lista o `git status` e recusa. Nunca
  use `--forcar` por conta própria: é perda de trabalho.
- **A branch não mergeada é mantida.** O script usa `git branch -d`, que recusa apagar branch
  não mergeada. NUNCA troque por `-D` (FT-05).
- Relate ao dono o que foi removido e se a branch ficou ou saiu.
