<p align="center">
  <img src="docs/assets/logo.svg" alt="Compra Direta" width="120">
</p>

<h1 align="center">Compra Direta</h1>

<p align="center">
  Cadastro de compras públicas sem licitação: convite a fornecedores, propostas,<br>
  apuração do vencedor por critério de julgamento e notificação assíncrona via RabbitMQ.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-17-0D47A1?logo=openjdk&logoColor=white" alt="Java 17">
  <img src="https://img.shields.io/badge/Spring_Boot-3.2.5-0D47A1?logo=springboot&logoColor=white" alt="Spring Boot 3.2.5">
  <img src="https://img.shields.io/badge/PostgreSQL-16-0D47A1?logo=postgresql&logoColor=white" alt="PostgreSQL 16">
  <img src="https://img.shields.io/badge/RabbitMQ-3.13-0D47A1?logo=rabbitmq&logoColor=white" alt="RabbitMQ 3.13">
  <img src="https://img.shields.io/badge/Liquibase-migrations-0D47A1?logo=liquibase&logoColor=white" alt="Liquibase">
  <br>
  <img src="https://img.shields.io/badge/Vue-2.6-1976D2?logo=vuedotjs&logoColor=white" alt="Vue 2.6">
  <img src="https://img.shields.io/badge/Vuetify-2.6-1976D2?logo=vuetify&logoColor=white" alt="Vuetify 2.6">
  <img src="https://img.shields.io/badge/Node-22-1976D2?logo=nodedotjs&logoColor=white" alt="Node 22">
  <img src="https://img.shields.io/badge/JUnit_5-Mockito-1976D2?logo=junit5&logoColor=white" alt="JUnit 5 e Mockito">
  <img src="https://img.shields.io/badge/ArchUnit-1.3-1976D2" alt="ArchUnit 1.3">
  <a href="AGENTS.md"><img src="https://img.shields.io/badge/contexto_para_IA-AGENTS.md-1976D2?logo=claude&logoColor=white" alt="Contexto para IA: AGENTS.md"></a>
</p>

<p align="center">
  <a href="#o-sistema">O sistema</a> ·
  <a href="#como-rodar">Como rodar</a> ·
  <a href="#arquitetura">Arquitetura</a> ·
  <a href="#decisões-de-design">Decisões de design</a> ·
  <a href="#desenvolvimento-com-ia">Desenvolvimento com IA</a> ·
  <a href="#documentação">Documentação</a>
</p>

---

## O sistema

Uma **compra direta** é a compra pública feita sem licitação, por dispensa ou por inexigibilidade.
A modalidade define o critério de julgamento e quantos fornecedores precisam ser convidados:

| Modalidade | Critério de julgamento | Convidados | O que a proposta traz |
|---|---|---|---|
| Dispensa de licitação | `MENOR_PRECO` | 3 ou mais | valor proposto |
| Dispensa de licitação | `MAIOR_DESCONTO` | 3 ou mais | percentual de desconto |
| Inexigibilidade | `NAO_SE_APLICA` | exatamente 1 (fonte exclusiva) | só o prazo de entrega |

```mermaid
%%{init: {'theme': 'base', 'themeVariables': {'primaryColor': '#e3f2fd', 'primaryTextColor': '#0d47a1', 'primaryBorderColor': '#1976d2', 'lineColor': '#1976d2', 'transitionLabelColor': '#0d47a1', 'edgeLabelBackground': '#e3f2fd'}}}%%
stateDiagram-v2
    direction LR
    [*] --> RASCUNHO
    RASCUNHO --> PUBLICADA: publicar (notifica os convidados)
    PUBLICADA --> HOMOLOGADA: apurar vencedor
    RASCUNHO --> CANCELADA: cancelar
    PUBLICADA --> CANCELADA: cancelar
```

A compra é editável em rascunho, recebe propostas depois de publicada e é homologada quando o
vencedor é apurado. Em empate, vence a proposta enviada primeiro.

## Como rodar

**Pré-requisitos:** Docker com Compose e [mise](https://mise.jdx.dev), que instala Java, Maven,
Node e jq nas versões fixadas em [`mise.toml`](mise.toml), só para este projeto.

```bash
mise install                 # ferramentas do projeto, sem instalação global
scripts/dev.sh hooks         # ativa os hooks de git (uma vez por clone)
scripts/dev.sh subir         # sobe tudo e só retorna quando backend e frontend respondem
```

O `subir` levanta o Postgres e o RabbitMQ pelo Docker Compose, espera os dois ficarem prontos,
instala as dependências do frontend na primeira vez e sobe o backend (o Liquibase cria o banco e a
carga inicial) e o frontend. Os logs ficam em `.run/backend.log` e `.run/frontend.log`.

| Serviço | Endereço |
|---|---|
| Frontend | http://localhost:8081 |
| API + Swagger | http://localhost:8080/swagger-ui.html |
| Painel do RabbitMQ | http://localhost:15672 (guest/guest) |

| Comando | Faz |
|---|---|
| `scripts/dev.sh status` | mostra o que está rodando, com portas, banco e vhost |
| `scripts/dev.sh derrubar` | para backend e frontend (`--infra` para também o Postgres e o RabbitMQ) |
| `scripts/demo.sh` | zera o banco e cria uma compra publicada, com propostas, para cada critério, pronta para apurar |
| `cd backend && ./mvnw test` | roda os testes, com as regras de arquitetura (ArchUnit) inclusas |

<details>
<summary><b>Sem o mise</b> (Java 17 e Node 22 já instalados)</summary>

```bash
docker compose up -d                              # Postgres + RabbitMQ
cd backend && ./mvnw spring-boot:run              # API em :8080 (Maven Wrapper, só exige Java 17)
cd frontend && npm ci && npm run serve            # em outro terminal, frontend em :8081
```

</details>

## Arquitetura

Backend em camadas, com o domínio isolado de framework. Os use cases são montados por factories
`@Configuration`, e o domínio só fala com o mundo externo por portas (interfaces).

| Camada | Contém | Pode importar |
|---|---|---|
| `domain` | entidades, use cases, portas, exceções | só `domain`, Lombok e JPA (só nas entidades) |
| `adapter` | controllers e consumidores (`entrypoint`); implementações das portas (`gateway`) | `domain` e frameworks |
| `application` | factories de beans e configuração (Swagger, CORS, RabbitMQ) | tudo |

Essas fronteiras são testadas pelo [`ArquiteturaTest`](backend/src/test/java/br/com/desafio/compradireta/ArquiteturaTest.java):
um `@Service` no domínio ou um import de `adapter` quebra o build.

### Notificação de publicação

```mermaid
%%{init: {'theme': 'base', 'themeVariables': {'primaryColor': '#e3f2fd', 'primaryTextColor': '#0d47a1', 'primaryBorderColor': '#1976d2', 'lineColor': '#1976d2', 'signalColor': '#1976d2', 'signalTextColor': '#1976d2', 'loopTextColor': '#1976d2', 'labelBoxBkgColor': '#e3f2fd', 'labelTextColor': '#0d47a1', 'noteBkgColor': '#e3f2fd', 'noteTextColor': '#0d47a1', 'noteBorderColor': '#1976d2'}}}%%
sequenceDiagram
    participant Usuario as Usuário
    participant Pub as PublicarCompraDireta
    participant DB as PostgreSQL
    participant MQ as RabbitMQ
    participant Con as Consumidor
    Usuario->>Pub: POST /publicar
    Pub->>DB: status PUBLICADA
    Pub->>MQ: compra-direta.publicada (id, número e data)
    Pub-->>Usuario: 200, sem esperar a notificação
    MQ->>Con: entrega pela fila notificar-fornecedores
    Con->>DB: relê a compra
    alt ainda aceita proposta
        Con->>DB: uma notificação por convidado (idempotente)
    else cancelada ou homologada enquanto esperava
        Con-->>Con: descarta com log, sem retry
    end
    Note over MQ,Con: falha no consumo: 3 tentativas, depois DLQ
```

## Decisões de design

- **Critério de julgamento como Strategy.** Uma classe por critério reúne tudo o que muda com
  ele: o que a proposta precisa trazer (`validarProposta`) e como o vencedor é apurado
  (`apurarVencedor`). Os use cases de proposta e de apuração pedem a estratégia a um resolvedor,
  sem `if` de critério, e um teste ArchUnit impede que dependam de uma estratégia concreta.
  Critério sem estratégia registrada é recusado com 422.
- **Um 4º critério** exige o valor no enum, a classe da estratégia com seu `@Bean`, e liberar o
  critério na validação da modalidade e na tela. A apuração não muda. O registro de proposta também
  não muda se o critério disputar um valor que a proposta já tem (preço ou desconto); um valor novo,
  como uma nota técnica, pede campo novo na proposta, changeset e repassá-lo no registro.
- **Notificação estritamente pelo RabbitMQ.** O domínio só conhece a porta; a topologia
  (exchange, fila, DLX e DLQ) é declarada em código, com nomes vindos de configuração. A mensagem
  leva o id e dados mínimos (número e data de publicação), e o consumidor relê a compra: se ela foi cancelada ou homologada enquanto a
  mensagem esperava, a mensagem é descartada com log, sem retry.
- **Idempotência em duas camadas:** checagem no use case e constraint única no banco, para
  entregas concorrentes.
- **Risco conhecido:** a publicação salva o status e depois manda a mensagem. Se o envio falhar,
  a compra fica publicada sem notificação. A correção completa é um *transactional outbox*
  ([`docs/MELHORIAS.md`](docs/MELHORIAS.md)).

## Desenvolvimento com IA

O projeto foi construído com Claude Code. O contexto foi escrito **antes** das features e é
versionado como código:

| O quê | Onde | Para quê |
|---|---|---|
| Ponto de entrada | [`AGENTS.md`](AGENTS.md) | resumo do sistema, comandos, limites e definição de pronto |
| Regras | [`.agents/rules/`](.agents/rules) | arquitetura, use case, portas, DI, testes, mensageria e persistência, com IDs citáveis |
| Skills | [`.agents/skills/`](.agents/skills) | subir o ambiente, abrir worktree isolada, criar use case, preparar demo, revisão adversarial |
| Hooks de git | [`.githooks/`](.githooks) | `pre-commit` roda os testes; `commit-msg` confere o formato; `pre-push` roda a revisão adversarial |

As regras foram postas à prova de três formas: viraram teste (ArchUnit, validado com violações
injetadas de propósito), um agente sem contexto implementou um endpoint só com o `AGENTS.md`, e
uma revisão adversarial tenta quebrar cada mudança antes do push. Os erros da IA e a regra que
nasceu de cada um estão em [`docs/PROCESSO-IA.md`](docs/PROCESSO-IA.md).

## Documentação

| Documento | Conteúdo |
|---|---|
| [`DESAFIO.md`](DESAFIO.md) · [`GUIDELINE.md`](GUIDELINE.md) · `DESAFIO-IA.html` | especificação e setup originais |
| [`AGENTS.md`](AGENTS.md) | contexto para agentes de IA (e para gente) |
| [`docs/PROCESSO-IA.md`](docs/PROCESSO-IA.md) | como a IA foi usada, onde errou e o que mudou |
| [`docs/MELHORIAS.md`](docs/MELHORIAS.md) | o que foi melhorado, o que fica para depois e o que depende do negócio |
