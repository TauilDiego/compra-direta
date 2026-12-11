# Testes

Escopo: `backend/src/test/java/**`
Leia quando: escrever ou alterar testes.
Verificação automática: `ConvencaoDeTestesTest` (TST-03).

## Regras

- **TST-01 · Espelho do pacote.** O teste de `X` DEVE se chamar `XTest` e ficar no mesmo pacote de
  `X`, só que em `src/test/java`.
- **TST-02 · Unitário, sem Spring.** Teste de use case, extended use case, estratégia e adapter
  DEVE ser unitário: `@ExtendWith(MockitoExtension.class)` quando há mock, nada de
  `@SpringBootTest`, banco ou broker. O objeto testado é montado no `@BeforeEach setUp()` pelo
  mesmo builder ou construtor que a factory usa. **Exceção: teste de integração da fila**, que pode
  subir um contexto Spring e usar o RabbitMQ real, como o `FilaNotificacaoIntegracaoTest` (na raiz
  do pacote, porque atravessa camadas). Ele DEVE:
  - ser **pulado**, e não falhar, sem broker (`@RabbitAvailable`, do `spring-rabbit-test`);
  - usar **filas e exchanges próprias**, com nome aleatório, e apagá-las no `@AfterAll`: o backend
    pode estar no ar consumindo as filas de verdade;
  - rodar **sem banco**: contexto só com as classes do fluxo e data providers simulados;
  - usar a configuração **real** (`RabbitMQConfig`, `application.yml`), nunca uma cópia;
  - esperar por condição com prazo (`Mockito.timeout`, `RabbitTemplate.receive(fila, prazo)`), sem
    `Thread.sleep`.
- **TST-03 · Nome.** Método de teste DEVE seguir `deve<Comportamento>Quando<Cenario>Test`, como em
  `deveLancarNegocioExceptionQuandoCompraNaoEstaEmRascunhoTest`.
- **TST-04 · AAA por linha em branco.** Arrange, Act e Assert separados por **uma linha em branco**,
  sem comentários `// arrange`, `// act` ou `// assert`.
- **TST-05 · O que mockar.** `@Mock` só para as dependências injetadas no objeto testado: portas
  (`I*DataProvider`, `I*Integration`) e extended use cases. Entidades (montadas por `builder()`),
  `Validator`, converters e enums são usados **de verdade**.
- **TST-06 · Stubs de salvar.** Para `salvar`, devolver o próprio argumento:
  `when(dp.salvar(any(X.class))).thenAnswer(invocation -> invocation.getArgument(0));`.
- **TST-07 · Asserções.** JUnit 5 (`assertEquals`, `assertThrows`, `assertDoesNotThrow`,
  `assertTrue`) e Mockito (`verify`, `never()`, `ArgumentCaptor`). NÃO adicione AssertJ, Hamcrest
  ou outra biblioteca (a dependência exige pedido, ver `AGENTS.md`).
- **TST-08 · Cobertura mínima por classe nova.** Um teste do caminho feliz + um teste para cada
  `Validator`/exceção que a classe lança. Se a classe decide algo (estratégia, idempotência), um
  teste por ramo da decisão.
- **TST-09 · Efeito colateral é verificado.** Quando o resultado de um método é um efeito (salvar,
  publicar), o teste DEVE verificar o efeito com `verify` ou `ArgumentCaptor`, não só a ausência
  de exceção. Quando o efeito NÃO deve acontecer (idempotência, validação falhou), `verify(...,
  never())`.
- **TST-10 · Dados auxiliares.** Montagem repetida de entidades vai num método `private` no fim da
  classe (`compraDiretaEmRascunho(...)`, `compraDiretaPublicadaComConvidado(...)`).
- **TST-11 · Controller não tem teste unitário.** O projeto não testa controllers (eles só
  delegam, ARQ-06). O mapeamento HTTP (status, corpo de erro do `GeneralExceptionHandler`) é
  verificado subindo o backend e chamando com `curl` (Definição de pronto, item 5). NÃO crie
  teste de controller com `@WebMvcTest`/MockMvc sem pedido.

## Comandos

```bash
cd backend
mvn test                                                  # tudo
mvn test -Dtest=RegistrarPropostaUseCaseTest              # uma classe
mvn test -Dtest='RegistrarPropostaUseCaseTest#deveLancarNegocioExceptionQuandoFornecedorJaEnviouPropostaTest'
```

## Exemplo correto

`domain/usecase/compradireta/publicar/PublicarCompraDiretaUseCaseTest.java`:

```java
@ExtendWith(MockitoExtension.class)
class PublicarCompraDiretaUseCaseTest {
    @Mock
    private ICompraDiretaDataProvider compraDiretaDataProvider;
    @Mock
    private INotificacaoFornecedorIntegration notificacaoFornecedorIntegration;

    private PublicarCompraDiretaUseCase publicarCompraDiretaUseCase;

    @BeforeEach
    void setUp() {
        publicarCompraDiretaUseCase = PublicarCompraDiretaUseCase.builder()
                .compraDiretaDataProvider(compraDiretaDataProvider)
                .notificacaoFornecedorIntegration(notificacaoFornecedorIntegration)
                .build();
    }

    @Test
    void devePublicarCompraDiretaQuandoCompraEmRascunhoTest() {
        Fornecedor fornecedor = Fornecedor.builder().id(1L).razaoSocial("Alpha").email("alpha@teste.com").build();
        CompraDireta compraDireta = compraDiretaEmRascunho(fornecedor);
        when(compraDiretaDataProvider.buscarPorId(10L)).thenReturn(Optional.of(compraDireta));
        when(compraDiretaDataProvider.salvar(any(CompraDireta.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CompraDiretaResumoOutput output = publicarCompraDiretaUseCase.executar(10L);

        assertEquals(StatusCompraDireta.PUBLICADA, output.getStatus());
        verify(notificacaoFornecedorIntegration).notificarPublicacao(compraDireta);
    }
```

## Contraexemplo

```java
@SpringBootTest                                  // TST-02: sobe contexto, banco e broker para testar um if
class ApurarVencedorTest {
    @Test
    void testApurar() {                          // TST-03
        // arrange                               // TST-04
        Validator validator = mock(Validator.class);   // TST-05: Validator é usado de verdade
```
