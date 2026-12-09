# Portas e adapters

Escopo: `domain/interfaces/**`, `adapter/gateway/**`
Leia quando: o domínio precisa de banco, fila ou qualquer recurso externo.

## Regras

- **PA-01 · Porta de dados.** Acesso a banco a partir do domínio DEVE passar por uma interface
  `I<Entidade>DataProvider` em `domain/interfaces/dataprovider/`.
- **PA-02 · Vocabulário das portas.** Métodos em português, com os verbos já usados: `salvar`,
  `buscarPorId` (retorna `Optional`), `buscarPor<Criterio>`, `listarTodas`/`listarTodos`,
  `listarPor<Criterio>`, `listarPorIds`, `existePor<Criterio>` (boolean), `contarPor<Criterio>`
  (long). Parâmetros e retornos são entidades, ids, `Optional`, `List` e primitivos. NUNCA tipos
  do Spring (`Page`, `Pageable`, `Specification`).
- **PA-03 · Implementação.** `<Entidade>DataProviderImpl implements I<Entidade>DataProvider` em
  `adapter/gateway/dataprovider/<agregado>/`, com **construtor escrito à mão** que recebe o
  `<Entidade>JpaRepository`, e cada método delegando a ele. NÃO DEVE ter anotação Spring: o bean
  nasce em `DataProviderFactory`.
- **PA-04 · JpaRepository.** `<Entidade>JpaRepository extends JpaRepository<<Entidade>, Long>` no
  mesmo pacote da implementação. Consultas derivadas com o nome em inglês do Spring Data
  (`findByCompraDiretaId`, `existsByCompraDiretaIdAndFornecedorId`). JPQL com `@Query` só quando a
  derivação não alcança (`CompraDiretaJpaRepository#contarPorAno`). O JpaRepository NÃO DEVE ser
  injetado em nada além da sua implementação de porta.
- **PA-05 · Porta de integração.** Recurso externo que não é banco (mensageria, serviço HTTP) DEVE
  ter uma interface `I<Assunto>Integration` em `domain/interfaces/integration/`, com implementação
  `<Assunto>IntegrationImpl` em `adapter/gateway/integration/<assunto>/`, sem anotação Spring, e
  bean em `application/factory/integration/IntegrationFactory`. O método da porta fala a
  linguagem do domínio (`notificarPublicacao(CompraDireta)`), não a da infra
  (`enviarMensagem(String exchange, ...)`). O termo "Integration" é o mesmo do `GUIDELINE.md`
  ("mocks apenas para dependências externas (DataProviders/Integrations)").
- **PA-06 · Teste mocka a porta.** Em teste de use case, a porta é `@Mock`. A implementação da
  porta, quando tem lógica além de delegar, ganha teste próprio (`testes.md`).

## Exemplo correto

`domain/interfaces/dataprovider/INotificacaoFornecedorDataProvider.java` +
`adapter/gateway/dataprovider/notificacao/NotificacaoFornecedorDataProviderImpl.java`:

```java
public interface INotificacaoFornecedorDataProvider {
    NotificacaoFornecedor salvar(NotificacaoFornecedor notificacaoFornecedor);
    boolean existePorCompraDiretaEFornecedor(Long compraDiretaId, Long fornecedorId);
    List<NotificacaoFornecedor> listarPorCompraDireta(Long compraDiretaId);
}

public class NotificacaoFornecedorDataProviderImpl implements INotificacaoFornecedorDataProvider {
    private final NotificacaoFornecedorJpaRepository repository;
    public NotificacaoFornecedorDataProviderImpl(NotificacaoFornecedorJpaRepository repository) {
        this.repository = repository;
    }
    @Override
    public boolean existePorCompraDiretaEFornecedor(Long compraDiretaId, Long fornecedorId) {
        return repository.existsByCompraDiretaIdAndFornecedorId(compraDiretaId, fornecedorId);
    }
    ...
}
```

## Contraexemplo

```java
@Builder
public class PublicarCompraDiretaUseCase {
    private final CompraDiretaJpaRepository repository;   // PA-01/PA-04: domínio vendo JpaRepository
    private final RabbitTemplate rabbitTemplate;          // PA-05: domínio vendo a infra da fila
```

Por quê: o use case passa a depender de Spring Data e AMQP, o teste unitário precisa de contexto
Spring ou de mocks de framework, e trocar a infra obriga a mexer no domínio.
