# Arquitetura

Escopo: `backend/src/main/java/br/com/desafio/compradireta/**`
Leia quando: criar uma classe nova ou decidir em que pacote ela mora.
Verificação automática: `ArquiteturaTest` (o ID da regra aparece na mensagem de falha).

## Regras

- **ARQ-01 · Três camadas.** Toda classe DEVE estar em `domain`, `adapter` ou `application`. A
  exceção é `CompraDiretaApplication`, na raiz do pacote.
- **ARQ-02 · O domínio não conhece as camadas de fora.** `domain/**` NÃO DEVE importar nada de
  `adapter/**` nem de `application/**`.
- **ARQ-03 · Domínio sem Spring.** `domain/**` NÃO DEVE importar `org.springframework.*`. Lombok é
  permitido.
- **ARQ-04 · JPA só nas entidades.** `jakarta.persistence.*` só DEVE aparecer em `domain/entity/**`.
  As entidades JPA **são** o modelo de domínio deste projeto: NÃO crie um modelo paralelo
  "puro" nem mappers entidade↔domínio.
- **ARQ-05 · O adapter não conhece a application.** `adapter/**` NÃO DEVE importar
  `application/**`. Quem liga adapter e domínio são as factories.
- **ARQ-06 · Controller fino.** O controller DEVE chamar `executar` e embrulhar o `Output` em
  `ResponseEntity`. A entrada segue a assinatura do use case (UC-03): se ele recebe `Long id`,
  o controller passa o `@PathVariable Long id` direto (`CompraDiretaController#buscar`); se recebe
  um `Input`, o controller o recebe como `@RequestBody` e completa o id do path com setter
  (`CompraDiretaController#cancelar`: `input.setId(id)`). NÃO DEVE conter regra de negócio,
  validação nem acesso a data provider. Não existe DTO de request separado.
- **ARQ-07 · Exceções de domínio viram HTTP em um lugar só.** `NegocioException` → 422,
  `RecursoNaoEncontradoException` → 404, qualquer outra → 500, tudo em
  `GeneralExceptionHandler`. NÃO DEVE haver try/catch para montar resposta HTTP no controller.

## Onde mora cada tipo de classe

| Tipo | Pacote | Exemplo real |
|---|---|---|
| Entidade JPA | `domain/entity/entities` | `CompraDireta` |
| Enum de domínio | `domain/constant` | `CriterioJulgamento` |
| Use case | `domain/usecase/<agregado>/<acao>` | `compradireta/publicar/PublicarCompraDiretaUseCase` |
| DTO compartilhado entre ações | `domain/usecase/<agregado>/dto` | `compradireta/dto/CompraDiretaResumoOutput` |
| Regra reutilizável sem efeito colateral | `domain/usecase/extended/<agregado>/<acao>` | `extended/compradireta/validarregras/` |
| Porta de dados | `domain/interfaces/dataprovider` | `ICompraDiretaDataProvider` |
| Porta de integração (fila, serviço externo) | `domain/interfaces/integration` | `INotificacaoFornecedorIntegration` |
| Exceção de domínio | `domain/exception` | `NegocioException` |
| Controller REST | `adapter/entrypoint/controller/<agregado>` | `compradireta/CompraDiretaController` |
| Consumidor de fila | `adapter/entrypoint/consumer/<agregado>` | `compradireta/CompraDiretaPublicadaConsumer` |
| Implementação de porta de dados + JpaRepository | `adapter/gateway/dataprovider/<agregado>` | `compradireta/CompraDiretaDataProviderImpl` |
| Implementação de porta de integração | `adapter/gateway/integration/<assunto>` | `notificacao/NotificacaoFornecedorIntegrationImpl` |
| Factory (montagem de beans) | `application/factory/<tipo>` | `usecase/CompraDiretaUseCaseFactory` |
| Configuração de infraestrutura | `application/config` | `WebConfig`, `SwaggerConfig`, `RabbitMQConfig` |

Nomes de pacote em minúsculas, sem separador (`compradireta`, `unidadecompradora`,
`categoriacompra`).

## Contraexemplo

```java
// domain/usecase/compradireta/publicar/PublicarCompraDiretaUseCase.java
import org.springframework.amqp.rabbit.core.RabbitTemplate;   // ARQ-03 violada
...
rabbitTemplate.convertAndSend("compra-direta.eventos", ...);  // domínio falando com infra
```

Por quê: amarra o domínio ao RabbitMQ, torna o use case impossível de testar sem broker e quebra o
`ArquiteturaTest`. O certo é uma porta em `domain/interfaces/integration` com implementação em
`adapter/gateway/integration` (`portas-e-adapters.md`).
