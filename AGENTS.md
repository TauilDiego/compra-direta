# AGENTS.md: Compra Direta

Ponto de entrada para agentes de IA (e para gente) neste repositório. As regras detalhadas ficam
em `.agents/rules/`. Este arquivo só resume e aponta para elas.

## O sistema

Cadastro de **Compra Direta**: compra pública que dispensa ou torna inexigível a licitação.

- **Modalidade × critério de julgamento × fornecedores convidados:**
  - `INEXIGIBILIDADE` → só `NAO_SE_APLICA` → exatamente **1** convidado (fonte exclusiva).
  - `DISPENSA_DE_LICITACAO` → `MENOR_PRECO` ou `MAIOR_DESCONTO` → no mínimo **3** convidados.
- **Status:** `RASCUNHO` (editável) → `PUBLICADA` (recebe propostas) → `HOMOLOGADA` (vencedor
  apurado). `CANCELADA` a partir de qualquer status anterior a `HOMOLOGADA`. `EM_JULGAMENTO` existe no enum e é
  aceito onde `PUBLICADA` é aceito, mas nenhum fluxo leva até ele.
- **Proposta** de fornecedor convidado: `valorProposto` (MENOR_PRECO), `percentualDesconto`
  (MAIOR_DESCONTO) ou nenhum dos dois (NAO_SE_APLICA), sempre com `prazoEntregaDias`.

Essas regras de negócio estão em `ValidarRegrasCompraDiretaExtendedUseCaseImpl`,
`RegistrarPropostaUseCase` e, o que depende do critério, nas estratégias de
`domain/usecase/extended/criteriojulgamento/`. **Não mude regra de negócio sem pedido explícito.**

## Stack

Java 17 · Spring Boot 3.2 (web, data-jpa, amqp) · PostgreSQL 16 · RabbitMQ 3.13 · Liquibase ·
Lombok · JUnit 5 + Mockito + ArchUnit · Vue 2.6 + Vuetify 2 + Vuex (frontend).
Ferramentas fixadas em `mise.toml` (Java temurin-17, Maven 3.9, Node 22, jq 1.7).

## Comandos

Tudo a partir da raiz do repo. Os comandos abaixo assumem o mise ativado no shell; sem isso,
prefixe com `mise exec --` (ex.: `mise exec -- mvn test`). **Em worktree, suba o backend e o
frontend com `scripts/dev.sh subir`**, que usa as portas, o banco e o vhost dela. O
`mvn spring-boot:run` direto usa as portas e o banco da main. Worktree criada fora da skill
`worktree-nova` não tem `.env.worktree`, e `scripts/dev.sh subir`/`derrubar` e `scripts/demo.sh`
recusam rodar nela.

| O quê | Comando |
|---|---|
| Infra (Postgres + RabbitMQ) | `docker compose up -d` |
| Backend (`:8080`) | `cd backend && mvn spring-boot:run` |
| Todos os testes | `cd backend && mvn test` (sem mise/Maven: `./mvnw test`, só exige Java 17) |
| Um teste / um método | `mvn test -Dtest=PublicarCompraDiretaUseCaseTest` / `-Dtest='Classe#metodo'` |
| Só as regras de arquitetura | `mvn test -Dtest='ArquiteturaTest,ConvencaoDeTestesTest'` |
| Frontend (`:8081`) | `cd frontend && npm ci && npm run serve` |
| Subir/derrubar tudo, inclusive em worktree | skills `subir-ambiente` / `derrubar-ambiente` |
| Ativar os hooks de git (uma vez por clone) | `scripts/dev.sh hooks` |

Swagger: `http://localhost:8080/swagger-ui.html` · RabbitMQ: `http://localhost:15672` (guest/guest).

## Camadas (raiz `br.com.desafio.compradireta`)

| Camada | Contém | Pode importar |
|---|---|---|
| `domain` | entidades JPA, enums, use cases, portas (`interfaces/`), exceções, `Validator` | só `domain`, Lombok e `jakarta.persistence` (este só em `domain/entity`) |
| `adapter` | `entrypoint` (controllers REST, consumidores de fila) e `gateway` (implementações das portas) | `domain` e frameworks |
| `application` | `factory/` (monta beans) e `config/` (Swagger, CORS, RabbitMQ) | tudo |

O domínio nunca importa `adapter`, `application` ou `org.springframework`. Isso é verificado pelo
`ArquiteturaTest`. Detalhes em `.agents/rules/arquitetura.md`.

## Rules: leia antes de mexer

| Arquivo | Leia quando |
|---|---|
| `.agents/rules/fluxo-de-trabalho.md` | **sempre**, antes de começar qualquer tarefa |
| `.agents/rules/arquitetura.md` | criar classe nova ou decidir em que pacote ela mora |
| `.agents/rules/use-case.md` | criar ou alterar use case, Input, Output, converter ou extended use case |
| `.agents/rules/portas-e-adapters.md` | o domínio precisa de banco, fila ou qualquer recurso externo |
| `.agents/rules/injecao-dependencia.md` | registrar bean, criar factory ou pensar em anotação Spring |
| `.agents/rules/testes.md` | escrever ou alterar testes |
| `.agents/rules/mensageria.md` | mexer em RabbitMQ: topologia, produtor, consumidor, DLQ |
| `.agents/rules/persistencia.md` | mudar entidade, tabela, changeset Liquibase ou carga de dados |

## Skills (`.agents/skills/`, também visíveis em `.claude/skills/`)

| Skill | Para quê |
|---|---|
| `subir-ambiente` / `derrubar-ambiente` | sobe ou derruba infra, backend e frontend da cópia atual (main ou worktree) |
| `worktree-nova` / `worktree-encerrar` | abre ou fecha uma frente de trabalho isolada (branch, banco, vhost e portas próprios) |
| `novo-use-case` | cria use case + Input/Output/converter + bean na factory + teste, no padrão do projeto |
| `preparar-demo` | zera o banco e cria compras nos 3 cenários de critério, prontas para apurar |
| `revisao-adversarial` | tenta quebrar as mudanças (regras, bugs, docs) e devolve relatório com evidência, sem corrigir |

## Hooks de git (`.githooks/`, ativados por `scripts/dev.sh hooks`)

| Hook | Faz | Bloqueia quando |
|---|---|---|
| `pre-commit` | roda a suíte do backend se o commit mexe em `backend/` | o build (compilação) ou algum teste falha (inclui `ArquiteturaTest`) |
| `commit-msg` | confere o formato do FT-05 | a 1ª linha não é `tipo(escopo): resumo` |
| `pre-push` | roda a skill `revisao-adversarial` (modo diff) num `claude -p` sobre os commits que vão subir; relatório em `.run/revisao-adversarial/` | há achado `ALTA` (`REVISAO_BLOQUEIA=0` sobe assim mesmo; `REVISAO_ADVERSARIAL=0` pula) |

Sem o CLI `claude`, o `pre-push` avisa e libera. `--no-verify` pula tudo e, para a IA, exige OK do
dono (FT-05).

## Definição de pronto

Uma tarefa só está pronta quando **tudo** abaixo é verdade, com evidência no relato final:

1. `mvn test` passa, citando o total de testes e os pulados (`ArquiteturaTest` incluso).
2. Toda classe nova com lógica tem teste no padrão de `testes.md`.
3. Todo use case, porta ou adapter novo está registrado na factory certa (`injecao-dependencia.md`).
4. Mudou o banco? Há **changeset novo** e o backend sobe com `ddl-auto: validate`.
5. O comportamento foi exercitado de verdade (curl, tela ou painel do RabbitMQ), e o resultado está
   no relato.
6. Surgiu padrão novo? A rule correspondente foi atualizada **no mesmo commit**.

## Limites: não faça sem pedir

- Editar changeset Liquibase já existente (sempre crie um novo).
- Alterar regra de negócio, status ou validação existente.
- Pôr anotação Spring no `domain` ou no `adapter/gateway`.
- Adicionar ou atualizar dependência no `pom.xml` ou no `package.json`.
- `git push`, reescrever histórico, mergear na `main` ou apagar branch.
- Instalar qualquer coisa fora do `mise.toml` / `docker compose`.

## Riscos conhecidos (pontos em aberto)

- **Publicação × mensagem:** `PublicarCompraDiretaUseCase` salva o status e depois publica no
  RabbitMQ. Se a publicação falhar, a compra fica `PUBLICADA` sem notificação. A correção completa
  é um *transactional outbox*, ainda não implementado (ver `mensageria.md`).
- **Carga inicial com prazo vencido:** as compras de `changelog-002` têm `data_limite_propostas`
  em 10/2026 e já não aceitam propostas. Para demonstrar, use a skill `preparar-demo`.
