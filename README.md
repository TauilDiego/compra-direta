# Compra Direta

Cadastro de compras diretas (dispensa e inexigibilidade de licitação): convite a fornecedores,
propostas, apuração do vencedor e notificação via RabbitMQ.

- Especificação e setup: [`DESAFIO.md`](DESAFIO.md), [`GUIDELINE.md`](GUIDELINE.md), `DESAFIO-IA.html`
- Contexto para IA: [`AGENTS.md`](AGENTS.md) e [`.agents/rules/`](.agents/rules)
- Roteiro da apresentação: [`docs/APRESENTACAO.md`](docs/APRESENTACAO.md)
- Processo com IA: [`docs/PROCESSO-IA.md`](docs/PROCESSO-IA.md) · Melhorias: [`docs/MELHORIAS.md`](docs/MELHORIAS.md)

Rodar tudo: `mise install && scripts/dev.sh subir` · Testes: `cd backend && ./mvnw test`

## Decisões de design

O critério de julgamento é um **Strategy**: uma classe por critério reúne tudo o que muda com
ele, ou seja, o que a proposta precisa trazer (`validarProposta`) e como o vencedor é apurado
(`apurarVencedor(List<Proposta>) → Proposta | NegocioException`). Esse contrato serve tanto aos
critérios que comparam propostas (menor preço e maior desconto, sobre uma base abstrata comum)
quanto à inexigibilidade, que só valida a proposta única. As estratégias são montadas na
`ExtendedUseCaseFactory` e indexadas por critério num resolvedor. Nem a apuração nem o registro de
proposta têm `if` de critério ou conhecem uma estratégia concreta, e um teste ArchUnit garante
isso. Um 4º critério é uma classe e um `@Bean`. A notificação passa
**estritamente pelo RabbitMQ**: o domínio só conhece a porta `INotificacaoFornecedorIntegration`,
a topologia (exchange, fila, DLX/DLQ) é declarada em código com nomes vindos de
`@ConfigurationProperties`, o consumidor é fino como um controller, e a idempotência tem duas
camadas, check no use case e constraint única no banco, para cobrir entregas concorrentes. As
regras do `AGENTS.md` descrevem o projeto como ele é (ex.: JPA permitido só nas entidades do
domínio). As mais importantes são executáveis via ArchUnit, e todas foram validadas com um agente
sem contexto antes das features.
