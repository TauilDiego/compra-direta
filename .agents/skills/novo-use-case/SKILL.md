---
name: novo-use-case
description: Cria um use case novo no padrão do projeto (pacote por ação, Input/Output/converter, @Builder, Validator), registra o bean na factory certa, expõe no controller quando pedido e escreve o teste unitário deve...Quando...Test. Use quando pedirem um use case, uma ação, uma consulta ou um endpoint novo no backend.
---

# novo-use-case

Antes de começar, leia `use-case.md`, `injecao-dependencia.md` e `testes.md` em `.agents/rules/`.
Se a tarefa toca mais de um arquivo, mande o plano antes (FT-01).

## Passo a passo

Exemplo: "buscar categoria de compra por id" → agregado `categoriacompra`, ação `buscar`.

1. **Pacote:** `domain/usecase/categoriacompra/buscar/` (UC-01).
2. **Output:** procure em `domain/usecase/<agregado>/` um Output com os mesmos campos.
   `CategoriaCompraOutput` já existe, mas em `categoriacompra/listar/`: como passa a ser usado
   por duas ações, mova ele e o converter para `categoriacompra/dto/` e ajuste os imports do
   `listar` (UC-12). Se não houver, crie `<Acao><Agregado>Output` com `@Getter @Builder
   @AllArgsConstructor` (UC-08).
3. **Converter** (só se criou Output novo) em `buscar/converter/`: `public final class`, construtor privado,
   `public static X converter(Y)` (UC-09).
4. **Input** só se houver mais de um parâmetro (UC-03, UC-07).
5. **Use case:**
   ```java
   @Builder
   public class BuscarCategoriaCompraUseCase {
       private final ICategoriaCompraDataProvider categoriaCompraDataProvider;

       public CategoriaCompraOutput executar(Long id) {
           CategoriaCompra categoriaCompra = categoriaCompraDataProvider.buscarPorId(id)
                   .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria de compra não encontrada"));
           return CategoriaCompraOutputConverter.converter(categoriaCompra);
       }
   }
   ```
6. **Porta:** se o data provider não tiver o método, acrescente na interface
   (`domain/interfaces/dataprovider`), na `*DataProviderImpl` e, se preciso, no `*JpaRepository`,
   seguindo o vocabulário de PA-02.
7. **Bean** na factory do agregado (DI-03), com o nome em lowerCamelCase (DI-05):
   ```java
   @Bean
   public BuscarCategoriaCompraUseCase buscarCategoriaCompraUseCase(
           ICategoriaCompraDataProvider categoriaCompraDataProvider) {
       return BuscarCategoriaCompraUseCase.builder()
               .categoriaCompraDataProvider(categoriaCompraDataProvider)
               .build();
   }
   ```
8. **Controller** (se pedido): injete o use case no controller do agregado (campo `private final`,
   `@RequiredArgsConstructor` já existe), um método com `@Operation(summary = "...")`,
   chamando só `executar` (ARQ-06).
9. **Teste** `BuscarCategoriaCompraUseCaseTest` no mesmo pacote em `src/test/java`: `@Mock` da porta,
   montagem pelo builder no `setUp`, caminho feliz + um teste por exceção (TST-08), nomes
   `deve...Quando...Test`, AAA separado por linha em branco.
10. **Pronto?** `mvn test` (o `ArquiteturaTest` verifica pacote, `executar` e ausência de Spring
    no domínio) e, se houver endpoint, `scripts/dev.sh subir --sem-frontend` + `curl` provando a
    resposta. Relate as duas saídas.

## Erros comuns

- Esquecer o `@Bean` (passo 7): compila, o teste unitário passa e a aplicação não sobe por falta
  do bean (ou o campo novo fica `null`, ver DI-07).
- Devolver a entidade em vez do Output (UC-04): o JSON expõe relacionamentos e pode entrar em
  recursão.
- `Optional.get()` em vez de `orElseThrow(RecursoNaoEncontradoException)`: vira 500 em vez de 404.
