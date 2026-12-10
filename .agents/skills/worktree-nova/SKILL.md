---
name: worktree-nova
description: Abre uma frente de trabalho isolada para uma feature nova (inclusive fora do escopo original do desafio) com branch feat/<slug>, git worktree em ../<repo>-wt/<slug> e database, vhost RabbitMQ e portas próprios, para rodar em paralelo à main sem uma interferir na outra. Use quando pedirem para começar uma feature nova, trabalhar em paralelo, abrir uma worktree ou isolar uma mudança.
---

# worktree-nova

## Fluxo de uma feature nova

1. **Plano primeiro (FT-01).** Antes de criar a worktree, mande ao dono um plano curto: objetivo,
   classes e arquivos que nascem ou mudam (com pacote, ver `arquitetura.md`), changeset se mexer
   no banco, testes e riscos. Só siga depois do OK. Se a feature muda regra de negócio, o OK
   precisa citar isso explicitamente (Limites, no `AGENTS.md`).
2. **Criar a worktree** (a partir da `main` commitada):
   ```bash
   scripts/dev.sh worktree-nova <slug-kebab-case>     # ex.: convite-por-email
   ```
   O script cria `feat/<slug>`, a worktree em `../<repo>-wt/<slug>`, o `.env.worktree` (slot N →
   backend `8080+10N`, frontend `8081+10N`, banco `compra_direta_<slug>`, vhost
   `compra-direta-<slug>`), roda `mise trust`, cria banco e vhost e roda `mvn test` para provar
   que a cópia nasceu saudável.
3. **Trabalhar só dentro dela.** `cd ../<repo>-wt/<slug>`. Todos os comandos (mise, mvn, npm,
   `scripts/dev.sh subir`) rodam dali. Nunca edite a cópia de outra frente (FT-06).
4. **Implementar seguindo as rules** e fechar com a "Definição de pronto" do `AGENTS.md`.
   Commits pequenos na branch `feat/<slug>` (FT-05).
5. **Entregar.** Relate ao dono a branch, os commits e as evidências. **O merge na `main` é do
   dono.** A IA não mergeia nem dá push.
6. **Encerrar** depois do merge (ou do abandono): skill `worktree-encerrar`.

## Por que tanto isolamento

Todas as cópias dividem os mesmos containers. Sem isolamento:
- **Banco:** o Liquibase da branch A aplica changeset que a branch B não conhece, e o histórico
  de changesets mistura branches.
- **RabbitMQ:** o consumidor da worktree A **consome as mensagens publicadas pela B** (mesma
  fila), e a notificação "some". Com vhost por worktree, cada uma tem exchange, fila e DLQ
  próprias.
- **Portas:** a segunda cópia não sobe.

O código não muda nada para isso: o Spring lê `SPRING_DATASOURCE_URL`,
`SPRING_RABBITMQ_VIRTUAL_HOST` e `SERVER_PORT` do ambiente, e o frontend lê `VUE_APP_API_URL`.

## Armadilhas

- **Worktree feita à mão (`git worktree add`) não tem `.env.worktree`.** `dev.sh subir`/`derrubar`
  e `demo.sh` recusam rodar nela, porque cairiam no banco, no vhost e nas portas da main. Abra a
  frente sempre pelo script.
- **Worktree nasce da `main` commitada.** O que não foi commitado na main não aparece nela.
- **`docker compose` dentro da worktree:** o nome de projeto é fixo (`name:` no
  `docker-compose.yml`). Sem isso o compose usaria o nome da pasta e tentaria criar containers
  duplicados com o mesmo `container_name`. Não remova o `name:`.
- **Changeset com o mesmo número em duas branches:** quem mergeia por último renumera (PER-09).
- **`mise` pede trust por caminho:** o script já roda `mise trust`. Se aparecer "not trusted",
  rode `mise trust` na raiz da worktree.
