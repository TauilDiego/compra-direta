# Injeção de dependência

Escopo: `application/factory/**`, `domain/**`, `adapter/**`
Leia quando: registrar um bean, criar uma factory ou pensar em pôr anotação Spring numa classe.
Verificação automática: `ArquiteturaTest` (DI-01, DI-02).

## Regras

- **DI-01 · Sem componente Spring no domínio nem no gateway.** Classes em `domain/**` e
  `adapter/gateway/**` NÃO DEVEM ter `@Component`, `@Service`, `@Repository` nem `@Autowired`.
  Elas são instanciadas nas factories.
- **DI-02 · Factory é `@Configuration`.** Toda classe em `application/factory/**` DEVE ter
  `@Configuration` e expor um método `@Bean` por objeto montado.
- **DI-03 · Qual factory.**

  | Objeto | Factory |
  |---|---|
  | Implementação de porta de dados | `factory/dataprovider/DataProviderFactory` |
  | Implementação de porta de integração | `factory/integration/IntegrationFactory` |
  | Use case de compra direta | `factory/usecase/CompraDiretaUseCaseFactory` |
  | Use case de proposta | `factory/usecase/PropostaUseCaseFactory` |
  | Use case de cadastro auxiliar ou notificação (fornecedor, unidade, categoria) | `factory/usecase/DominioUseCaseFactory` |
  | Extended use case e estratégias de domínio | `factory/extended/ExtendedUseCaseFactory` |

- **DI-04 · Como montar.** Use case e extended use case: `XUseCase.builder().dep(dep).build()`.
  Implementação de porta: `new XDataProviderImpl(repository)` com retorno tipado pela **interface**
  (`public ICompraDiretaDataProvider compraDiretaDataProvider(...)`). As dependências chegam como
  parâmetros do método `@Bean`, nunca por `@Autowired` em campo.
- **DI-05 · Nome do bean.** O nome do método `@Bean` DEVE ser o nome da classe (ou da porta, sem o
  `I`) em lowerCamelCase: `publicarCompraDiretaUseCase`, `compraDiretaDataProvider`.
- **DI-06 · Onde anotação Spring é permitida.** Só em `application/**` (`@Configuration`, `@Bean`,
  `@ConfigurationProperties`) e em `adapter/entrypoint/**`, ou seja, em quem *recebe* chamadas de
  fora: `@RestController`, `@RestControllerAdvice` e o consumidor de fila (`@Component` +
  `@RabbitListener`), injetados por construtor com `@RequiredArgsConstructor`.
- **DI-07 · Mudou a dependência, mudou a factory.** Ao adicionar um campo num use case, o `@Bean`
  correspondente DEVE passar a recebê-lo e repassá-lo ao builder. Senão o campo fica `null` em
  runtime e nenhum teste unitário percebe.

## Exemplo correto

`application/factory/usecase/CompraDiretaUseCaseFactory.java#publicarCompraDiretaUseCase` e
`application/factory/dataprovider/DataProviderFactory.java#compraDiretaDataProvider`:

```java
@Bean
public PublicarCompraDiretaUseCase publicarCompraDiretaUseCase(ICompraDiretaDataProvider compraDiretaDataProvider,
        INotificacaoFornecedorIntegration notificacaoFornecedorIntegration) {
    return PublicarCompraDiretaUseCase.builder()
            .compraDiretaDataProvider(compraDiretaDataProvider)
            .notificacaoFornecedorIntegration(notificacaoFornecedorIntegration)
            .build();
}

@Bean
public ICompraDiretaDataProvider compraDiretaDataProvider(CompraDiretaJpaRepository repository) {
    return new CompraDiretaDataProviderImpl(repository);
}
```

## Contraexemplo

```java
@Component                                               // DI-01
public class NotificacaoFornecedorIntegrationImpl implements INotificacaoFornecedorIntegration {
    @Autowired private RabbitTemplate rabbitTemplate;    // DI-04
```

Por quê: o projeto inteiro é montado explicitamente nas factories. Um bean "mágico" por
component scan foge do padrão, esconde a dependência e quebra o `ArquiteturaTest`.

## Armadilha conhecida

DI-07 é a falha mais provável com IA: o teste unitário monta o use case pelo builder e passa, mas
a factory continua sem o campo novo. Depois de mexer em dependência, suba o backend (ou rode o
fluxo) para provar que o bean está completo.
