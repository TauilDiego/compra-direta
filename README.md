# Compra Direta

Cadastro de compras diretas (dispensa e inexigibilidade de licitação): convite a fornecedores,
propostas, apuração do vencedor e notificação via RabbitMQ.

- Especificação e setup: [`DESAFIO.md`](DESAFIO.md), [`GUIDELINE.md`](GUIDELINE.md), `DESAFIO-IA.html`
- Contexto para IA: [`AGENTS.md`](AGENTS.md) e [`.agents/rules/`](.agents/rules)
- Roteiro da apresentação: [`docs/APRESENTACAO.md`](docs/APRESENTACAO.md)
- Processo com IA: [`docs/PROCESSO-IA.md`](docs/PROCESSO-IA.md) · Melhorias: [`docs/MELHORIAS.md`](docs/MELHORIAS.md)

Rodar tudo: `mise install && scripts/dev.sh subir` · Testes: `cd backend && ./mvnw test`

## Decisões de design

A apuração usa **Strategy** com uma interface única,
`apurar(List<Proposta>) → Proposta | NegocioException`, que serve tanto aos critérios que
comparam propostas (menor preço e maior desconto, sobre uma base abstrata comum) quanto à
inexigibilidade, que só valida a proposta única. As estratégias são montadas na
`ExtendedUseCaseFactory` e indexadas por critério num resolvedor. O use case não tem `if` e não
conhece nenhuma estratégia concreta, e um teste ArchUnit garante isso. A notificação passa
**estritamente pelo RabbitMQ**: o domínio só conhece a porta `INotificacaoFornecedorIntegration`,
a topologia (exchange, fila, DLX/DLQ) é declarada em código com nomes vindos de
`@ConfigurationProperties`, o consumidor é fino como um controller, e a idempotência tem duas
camadas, check no use case e constraint única no banco, para cobrir entregas concorrentes. As
regras do `AGENTS.md` descrevem o projeto como ele é (ex.: JPA permitido só nas entidades do
domínio). As mais importantes são executáveis via ArchUnit, e todas foram validadas com um agente
sem contexto antes das features.
