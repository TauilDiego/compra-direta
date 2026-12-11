# Mensageria (RabbitMQ)

Escopo: `application/config/Rabbit*`, `application/config/MensageriaProperties`,
`domain/interfaces/integration/**`, `adapter/gateway/integration/**`,
`adapter/entrypoint/consumer/**`, bloco `compra-direta.mensageria` do `application.yml`.
Leia quando: mexer em topologia, produtor, consumidor, retry ou DLQ.

> Padrão introduzido pela Feature 1. Os exemplos apontam para os arquivos reais.

## Regras

- **MSG-01 · Comunicação só pela fila.** Processamento disparado por evento de domínio (ex.:
  compra publicada) DEVE acontecer no consumidor da fila. O use case que gera o evento NÃO DEVE
  chamar diretamente o use case que o processa.
- **MSG-02 · Domínio publica por porta.** O use case publica via porta
  `I<Assunto>Integration` (`portas-e-adapters.md`, PA-05). `RabbitTemplate` só existe em
  `adapter/gateway/integration/**`.
- **MSG-03 · Topologia declarada em código.** Exchange, filas, DLX, DLQ e bindings DEVEM ser beans
  em `application/config/RabbitMQConfig`. Tudo `durable`. NADA criado à mão no painel.
- **MSG-04 · Nomes vêm de propriedades.** Nomes de exchange, routing key e filas DEVEM vir do bloco
  `compra-direta.mensageria` do `application.yml`, lido por `MensageriaProperties`
  (`@ConfigurationProperties`, em `application/config`). NÃO DEVE haver string de exchange ou fila
  repetida no código. Como o adapter não importa `application` (ARQ-05), a factory passa os nomes
  ao adapter pelo construtor, e o consumidor usa o placeholder
  `@RabbitListener(queues = "${compra-direta.mensageria.fila-notificacao}")`.
- **MSG-05 · Convenção de nomes.** Exchange de eventos `compra-direta.eventos` (topic). Routing key
  `compra-direta.<evento>` (`compra-direta.publicada`). Fila `<routing-key>.<acao>`
  (`compra-direta.publicada.notificar-fornecedores`). DLX `<exchange>.dlx`. DLQ `<fila>.dlq`.
- **MSG-06 · Toda fila de consumo tem DLQ.** A fila DEVE declarar `x-dead-letter-exchange` e
  `x-dead-letter-routing-key` apontando para a sua DLQ.
- **MSG-07 · Retry limitado, depois DLQ.** Falha no consumidor é retentada pelo container
  (`spring.rabbitmq.listener.simple.retry`: 3 tentativas com backoff exponencial). Esgotadas as
  tentativas, a mensagem é rejeitada sem requeue e vai para a DLQ
  (`default-requeue-rejected: false`). O consumidor NÃO DEVE capturar e engolir exceção para
  "não travar a fila" (FT-03).
- **MSG-08 · Mensagem é contrato pequeno em JSON.** Payload com ids e dados mínimos do evento
  (`compraDiretaId`, `numero`, `dataPublicacao`), serializado com `Jackson2JsonMessageConverter`
  usando o `ObjectMapper` do Spring. NUNCA trafegue entidade JPA. O consumidor relê o estado atual
  do banco pela porta, que é a fonte da verdade.
- **MSG-09 · Consumidor fino.** O consumidor (`adapter/entrypoint/consumer/<agregado>/`, `@Component`
  + `@RabbitListener`) só converte a mensagem e chama `executar` de um use case, como o controller
  (ARQ-06). A regra fica no use case, testável sem broker.
- **MSG-10 · Idempotência em duas camadas.** Processar a mesma mensagem duas vezes NÃO DEVE
  duplicar efeito: (1) o use case checa antes de gravar (`existePorCompraDiretaEFornecedor`) e
  (2) o banco garante com constraint única. Se duas entregas correrem em paralelo, a segunda
  falha na constraint, é retentada e, na nova tentativa, o check (1) a descarta.
- **MSG-11 · Publicação depois de persistir.** O use case publica **depois** do `salvar`. Risco
  aceito e documentado: falha na publicação deixa o estado salvo sem evento (ver "Riscos
  conhecidos" no `AGENTS.md`). A correção definitiva é um outbox, que exige pedido.
- **MSG-12 · Revalidar o estado no consumo.** A mensagem diz o que aconteceu quando foi publicada,
  não o estado de agora: ela pode esperar na fila (backend fora, retry, acúmulo) enquanto o
  agregado muda. O use case do consumidor DEVE reler o agregado (MSG-08) e conferir se o efeito
  ainda faz sentido. Mensagem obsoleta é **descartada com log**: o use case devolve um Output
  que diz que ignorou e por quê (`ignoradaPorStatus`, `statusCompraDireta`), sem gravar nada, e o
  consumidor loga em INFO e confirma. NÃO DEVE lançar exceção, porque não é falha: exceção
  levaria a retry e DLQ (MSG-07) de algo que nunca vai dar certo. Exemplo:
  `RegistrarNotificacoesPublicacaoUseCase` só notifica compra `PUBLICADA` ou `EM_JULGAMENTO` (o
  mesmo par que aceita proposta em `RegistrarPropostaUseCase`). Compra cancelada ou homologada
  enquanto a mensagem esperava não tem a quem convidar.

## Exemplo correto

| Peça | Arquivo |
|---|---|
| Porta | `domain/interfaces/integration/INotificacaoFornecedorIntegration` (`notificarPublicacao(CompraDireta)`) |
| Uso da porta, depois do `salvar` | `PublicarCompraDiretaUseCase` |
| Produtor + contrato + converter | `adapter/gateway/integration/notificacao/` (`NotificacaoFornecedorIntegrationImpl`, `CompraDiretaPublicadaMessage`, `CompraDiretaPublicadaMessageConverter`) |
| Montagem do produtor | `application/factory/integration/IntegrationFactory` |
| Topologia + conversor JSON | `application/config/RabbitMQConfig` |
| Nomes | `application/config/MensageriaProperties` + bloco `compra-direta.mensageria` do `application.yml` |
| Retry/DLQ | `spring.rabbitmq.listener.simple` no `application.yml` |
| Consumidor fino | `adapter/entrypoint/consumer/compradireta/CompraDiretaPublicadaConsumer` |
| Regra idempotente e revalidação do status (MSG-12) | `domain/usecase/notificacao/registrar/RegistrarNotificacoesPublicacaoUseCase` |
| Constraint única | `changelog-003-notificacao-idempotencia.xml` |
| Teste do fluxo no broker real (TST-02) | `FilaNotificacaoIntegracaoTest`: da porta à notificação, idempotência da MSG-10 (só a camada 1), 3 tentativas e DLQ |

**Contrato da mensagem:** mora com o produtor (`adapter/gateway/integration/<assunto>/`), e o
consumidor o importa. Num sistema distribuído cada lado teria a sua cópia. Aqui produtor e
consumidor estão no mesmo deploy, e um contrato único evita divergência silenciosa.

## Contraexemplo

```java
@RabbitListener(queues = "compra-direta.publicada.notificar-fornecedores")   // MSG-04: nome fixo
public void receber(CompraDireta compra) {                                   // MSG-08: entidade na fila
    try {
        compra.getFornecedoresConvidados().forEach(c -> repository.save(...)); // MSG-09/MSG-10: regra e
    } catch (Exception e) {                                                   // gravação no consumidor,
        log.error("falhou", e);                                               // sem idempotência
    }                                                                         // MSG-07: engoliu o erro,
}                                                                             // a mensagem some sem DLQ
```

## Verificação manual

Painel `http://localhost:15672` → *Queues* (os números do painel atualizam a cada ~5 s; durante o
retry, 1 s + 2 s, a mensagem ainda aparece na fila principal): a fila principal e a `.dlq` existem; publicar uma
compra faz a fila principal processar a mensagem; `GET /api/compras-diretas/{id}/notificacoes`
lista um registro por fornecedor convidado; republicar a mesma mensagem pelo painel (*Publish
message*, com `content_type = application/json`) não cria registro novo, e o log do consumidor
diz "0 notificação(ões) registrada(s), N já existente(s)"; uma mensagem com `compraDiretaId`
inexistente é retentada 3 vezes (`Retries exhausted` no log) e termina na `.dlq`; republicar a
mensagem de uma compra já cancelada não cria registro, o log diz "ignorada: status CANCELADA" e a
`.dlq` continua vazia (MSG-12).
