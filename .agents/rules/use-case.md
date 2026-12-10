# Use cases

Escopo: `backend/src/main/java/br/com/desafio/compradireta/domain/usecase/**`
Leia quando: criar ou alterar use case, Input, Output, converter ou extended use case.
Atalho: skill `novo-use-case`.

## Regras

- **UC-01 · Um pacote por ação.** Use case DEVE morar em `domain/usecase/<agregado>/<acao>/`,
  com o nome `<Acao><Agregado>UseCase`, verbo no infinitivo: `CriarCompraDiretaUseCase`,
  `ListarPropostasPorCompraUseCase`, `ApurarVencedorCompraDiretaUseCase`. Input, Output e
  `converter/` da ação ficam no mesmo pacote.
- **UC-02 · Montagem por builder.** Use case DEVE ser classe concreta anotada com `@Builder`
  (Lombok), com as dependências como campos `private final`, tipados pela **interface** da porta
  ou do extended use case. NÃO DEVE ter construtor escrito à mão, setter nem anotação Spring.
- **UC-03 · Um ponto de entrada.** O único método público, fora o `builder()` gerado pelo Lombok,
  DEVE ser `executar(...)`; o resto é `private`. Recebe um
  `Long id` quando só precisa do id (`PublicarCompraDiretaUseCase#executar(Long)`) e um `Input`
  quando há mais de um campo (`CriarCompraDiretaUseCase#executar(CriarCompraDiretaInput)`).
- **UC-04 · Devolve Output, nunca entidade.** `executar` DEVE devolver um `Output` (ou `List` de
  Output). Quando ele vem de uma entidade, é montado por um converter. Quando é um resumo
  calculado no próprio use case (contadores), pelo builder do Output
  (`RegistrarNotificacoesPublicacaoUseCase`). Ações que mudam o status de uma compra devolvem
  `CompraDiretaResumoOutput` via `CompraDiretaResumoOutputConverter.converter(...)`.
- **UC-05 · Validação.** Regra violada DEVE usar `Validator.isTrue / notNull / notBlank`, que lança
  `NegocioException`. Recurso inexistente DEVE usar
  `.orElseThrow(() -> new RecursoNaoEncontradoException("<Recurso> não encontrado(a)"))`, com o
  gênero do recurso ("Compra direta não encontrada", "Fornecedor não encontrado"). Mensagens em
  português, legíveis pelo usuário final (aparecem na tela). NÃO DEVE lançar
  `IllegalArgumentException`, `RuntimeException` genérica nem exceção nova sem necessidade.
- **UC-06 · Ordem dentro de `executar`.** Buscar o agregado (404) → validar status e regras (422) →
  alterar → `salvar` pelo data provider → converter. Exemplo: `CancelarCompraDiretaUseCase`.
- **UC-07 · Input.** Classe com `@Getter @Setter @NoArgsConstructor @AllArgsConstructor`. É mutável
  porque o controller completa o id com setter. Sem lógica.
- **UC-08 · Output.** Classe com `@Getter @Builder @AllArgsConstructor`, imutável. Sem lógica.
- **UC-09 · Converter.** `public final class <Algo>Converter` com construtor privado e método
  `public static <Destino> converter(<Origem>)`. Fica em `<acao>/converter/`, ou em
  `<agregado>/dto/` quando o DTO é compartilhado entre ações
  (`CompraDiretaResumoOutputConverter`).
- **UC-12 · DTO usado por mais de uma ação mora em `dto/`.** Uma ação NÃO DEVE importar Input,
  Output ou converter do pacote de outra ação. Se uma ação nova precisa de um Output que hoje está
  em `<agregado>/<outra-acao>/`, ele (e o converter) DEVE ser movido para `<agregado>/dto/`, como
  `proposta/dto/PropostaOutput`, usado por `listar` e `registrar`. Esse movimento é parte da
  tarefa, não refatoração fora de escopo.
- **UC-10 · Extended use case.** Regra de domínio reaproveitável e **sem efeito colateral** (não
  acessa data provider nem integração) DEVE ser um extended use case: interface
  `I<Acao><Agregado>ExtendedUseCase` + `<Acao><Agregado>ExtendedUseCaseImpl` com `@Builder`, em
  `domain/usecase/extended/<agregado>/<acao>/`, com bean em `ExtendedUseCaseFactory`. Quem usa
  recebe a interface. Exemplo: `IValidarRegrasCompraDiretaExtendedUseCase`.
- **UC-11 · Sem `if`/`switch` por enum de domínio para escolher algoritmo.** Quando o
  comportamento varia por `CriterioJulgamento` (ou outro enum), a variação DEVE ser uma estratégia
  polimórfica (ver "Decisões"). NÃO DEVE crescer uma cadeia de `if`/`switch` no use case. Se o
  que varia é o critério de julgamento, o lugar é a estratégia do critério que já existe, e não
  uma estratégia paralela.

## Exemplo correto

`domain/usecase/compradireta/cancelar/CancelarCompraDiretaUseCase.java`:

```java
@Builder
public class CancelarCompraDiretaUseCase {
    private final ICompraDiretaDataProvider compraDiretaDataProvider;

    public CompraDiretaResumoOutput executar(CancelarCompraDiretaInput input) {
        CompraDireta compraDireta = compraDiretaDataProvider.buscarPorId(input.getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Compra direta não encontrada"));
        Validator.isTrue(compraDireta.getStatus() != StatusCompraDireta.HOMOLOGADA
                        && compraDireta.getStatus() != StatusCompraDireta.CANCELADA,
                "Compras diretas homologadas ou já canceladas não podem ser canceladas");
        ...
        return CompraDiretaResumoOutputConverter.converter(compraDiretaDataProvider.salvar(compraDireta));
    }
}
```

## Contraexemplo

```java
@Service                                   // UC-02: anotação Spring no domínio
public class PublicarCompraDireta {        // UC-01: sem o sufixo UseCase
    @Autowired ICompraDiretaDataProvider dp;
    public CompraDireta publicar(Long id) {          // UC-03 e UC-04: nome e retorno errados
        CompraDireta c = dp.buscarPorId(id).get();   // UC-05: NoSuchElementException vira 500, não 404
        if (c.getStatus() != RASCUNHO) throw new RuntimeException("erro");  // UC-05
```

## Decisões

Padrões que este projeto adotou a partir do desafio.

- **Estratégia por critério de julgamento** (Feature 2, estendida ao registro de proposta). O
  que muda conforme o critério na proposta e na apuração mora numa classe por critério, em
  `domain/usecase/extended/criteriojulgamento/`, ao lado dos extended use cases, porque também é
  regra pura sem efeito colateral:
  - `ICriterioJulgamentoStrategy`: `getCriterioJulgamento()`, `void validarProposta(Proposta)`
    (o que a proposta precisa trazer) e `Proposta apurarVencedor(List<Proposta>)`. Os dois
    métodos lançam `NegocioException` quando a regra não é atendida. O contrato de apuração
    acomoda tanto quem compara quanto quem só valida.
  - `CriterioPorComparacaoStrategy` (abstrata): base de quem disputa por um valor. Exige o valor
    na proposta, maior que zero, e apura pela ordem do melhor para o pior (empate → a proposta
    enviada primeiro vence). Implementações: `CriterioMenorPrecoStrategy` e
    `CriterioMaiorDescontoStrategy`, que só dizem qual é o valor, o nome dele nas mensagens e a ordem.
  - `CriterioNaoSeAplicaStrategy`: não exige valor e apura validando exatamente 1 proposta.
  - `CriterioJulgamentoStrategyResolver`: recebe a lista de estratégias, indexa por critério
    (recusa critério duplicado na subida) e resolve com `NegocioException` se faltar estratégia.
  - Quem usa: `RegistrarPropostaUseCase` (`validarProposta`) e `ApurarVencedorCompraDiretaUseCase`
    (`apurarVencedor`), os dois pelo resolvedor.
  - Nome: `Criterio<Variante>Strategy`, com `I` só na interface (não há um único `Impl`).
  - Montagem: um `@Bean` por estratégia (retorno `ICriterioJulgamentoStrategy`) e o resolvedor
    recebendo `List<ICriterioJulgamentoStrategy>`, em `ExtendedUseCaseFactory`.
  - **Critério novo:** valor no enum `CriterioJulgamento` + uma classe `Criterio...Strategy` com o
    seu `@Bean` + liberar o critério para a modalidade em
    `ValidarRegrasCompraDiretaExtendedUseCaseImpl` (hoje só aceita os 3 critérios atuais) + no
    frontend (`frontend/src/core/constants/criterio-julgamento.js` e as telas que usam a lista).
    O use case de apuração e o resolvedor não mudam, e um critério sem estratégia é recusado com
    422 pelo resolvedor. O de registro de proposta só não muda se o critério disputar um valor que
    a `Proposta` já tem (`valorProposto` ou `percentualDesconto`). Um valor novo (ex.: nota técnica)
    exige campo na entidade `Proposta`, changeset, campo no Input e no Output, e repassá-lo no
    `RegistrarPropostaUseCase`, que monta a proposta campo a campo. O `ArquiteturaTest` (UC-11) só impede os use cases de
    depender de uma estratégia concreta: ele não detecta um `if` de critério, que continua sendo
    assunto de revisão.
