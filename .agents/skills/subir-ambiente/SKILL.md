---
name: subir-ambiente
description: Sobe Postgres + RabbitMQ (se preciso), o backend e o frontend da cópia atual do repo (main ou worktree), cada um na porta, banco e vhost dessa cópia, e só retorna quando os dois respondem. Use quando pedirem para rodar, subir ou iniciar o app, o backend ou o frontend.
---

# subir-ambiente

```bash
scripts/dev.sh subir                 # infra + backend + frontend
scripts/dev.sh subir --sem-frontend  # só infra + backend (testar API, mensageria)
scripts/dev.sh status                # o que está rodando em cada cópia
```

Rode a partir da raiz da cópia em que você está trabalhando. O script lê o `.env.worktree` dela
(sem arquivo = main: backend `:8080`, frontend `:8081`, banco `compra_direta`, vhost `/`). Numa
worktree sem o arquivo (criada fora da skill `worktree-nova`) o script recusa rodar, para não
usar o banco, o vhost e as portas da main.

O que ele faz, em ordem:
1. Sobe a infra pelo `docker-compose.yml` **da main** (nome de projeto fixo
   `compra-direta-desafio`), se os containers não estiverem rodando, e espera Postgres e
   RabbitMQ responderem.
2. Em worktree, garante o database e o vhost dela.
3. Sobe o backend com `SERVER_PORT`, `SPRING_DATASOURCE_URL` e `SPRING_RABBITMQ_VIRTUAL_HOST` da
   cópia (`mvn spring-boot:run` via mise) e espera `/v3/api-docs` responder. Log em `.run/backend.log`.
4. Sobe o frontend com `VUE_APP_API_URL` apontando para o backend da cópia e
   `npm run serve -- --port <porta>`. Log em `.run/frontend.log`.

Ao terminar, relate as URLs e a linha `Started CompraDiretaApplication` do log (FT-02).

## Armadilhas

- **Processo em background que trava o chamador.** Os servidores sobem com
  `(cd dir && exec setsid nohup cmd) </dev/null >log 2>&1 &`. Se o redirecionamento ficar só no
  comando final, o bash intermediário segura o stdout de quem chamou, e um
  `scripts/dev.sh subir | tail` nunca termina. Aconteceu na primeira versão do script
  (ver `docs/PROCESSO-IA.md`).
- **Porta ocupada.** O script recusa subir em porta em uso em vez de "matar o que estiver lá".
  Rode `status`: pode ser outra worktree ou um backend esquecido.
- **Backend não sobe com `Validation Failed` do Liquibase:** alguém editou changeset aplicado
  (PER-02). Não "conserte" apagando o banco sem entender qual changeset mudou.
