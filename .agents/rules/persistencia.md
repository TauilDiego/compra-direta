# Persistência

Escopo: `domain/entity/**`, `backend/src/main/resources/migration/**`, `application.yml` (bloco `jpa`/`liquibase`)
Leia quando: mudar entidade, tabela, changeset Liquibase ou carga de dados.

## Regras

- **PER-01 · Schema só por Liquibase.** O schema é criado pelo Liquibase
  (`migration/database/master.xml`), e o Hibernate só valida (`ddl-auto: validate`). NÃO DEVE
  mudar `ddl-auto` para `update`/`create` nem criar tabela por anotação.
- **PER-02 · Changeset aplicado é imutável.** NUNCA edite um changeset que já está em
  `changelog-001-estrutura.xml`, `changelog-002-carga-dados.xml` ou em qualquer changelog já
  mergeado. O Liquibase grava o checksum e a aplicação não sobe. Mudança = changeset novo.
- **PER-03 · Um arquivo por assunto.** Mudança nova DEVE ir num arquivo novo
  `changelog-NNN-<assunto-kebab>.xml`, com NNN sequencial (veja o maior NNN em
  `migration/database/` e use o seguinte; hoje, `004`), incluído no fim do `master.xml` com
  `relativeToChangelogFile="true"`.
- **PER-04 · Identificação do changeset.** `id="NNN-<descricao-kebab>"`, com numeração própria
  dentro de cada arquivo (começa em `001`, como nos dois existentes), e `author="desafio"`.
- **PER-05 · Nomes no banco.** Tabelas e colunas em `snake_case`; FKs `fk_<tabela>_<referenciada>`;
  constraint única `uk_<tabela>_<colunas>`. A coluna da entidade com nome composto DEVE ter
  `@Column(name = "...")` ou `@JoinColumn(name = "...")` explícito.
- **PER-06 · Entidade.** `@Entity @Table(name = "...")` + Lombok `@Getter @Setter @Builder
  @NoArgsConstructor @AllArgsConstructor`; `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id`; enum com `@Enumerated(EnumType.STRING)` em coluna `VARCHAR`; coleções
  inicializadas com `@Builder.Default ... = new ArrayList<>()`. Exemplo: `CompraDireta`.
- **PER-07 · Entidade e changeset andam juntos.** Campo novo na entidade sem changeset (ou o
  contrário) quebra o `validate` na subida. Os dois DEVEM estar no mesmo commit.
- **PER-08 · Carga de dados.** Dado de referência (unidades, categorias, fornecedores) vai em
  changeset de `insert`. Dado de **demonstração** que depende de data (prazo de proposta) NÃO DEVE
  ir em changeset com data fixa, porque vence. Ele é criado pela API, via skill `preparar-demo`.
- **PER-09 · Worktrees em paralelo.** Cada worktree tem banco próprio (skill `worktree-nova`),
  então um changeset de uma branch nunca é aplicado no banco de outra. Se duas branches criarem o
  mesmo `NNN`, a que for mergeada por último renumera o arquivo antes do merge.

## Exemplo correto

`changelog-001-estrutura.xml`, changeset `008-criar-tabela-notificacao-fornecedor`:

```xml
<changeSet id="008-criar-tabela-notificacao-fornecedor" author="desafio">
    <createTable tableName="notificacao_fornecedor">
        <column name="id" type="BIGINT" autoIncrement="true">
            <constraints primaryKey="true" nullable="false"/>
        </column>
        ...
    </createTable>
    <addForeignKeyConstraint baseTableName="notificacao_fornecedor" baseColumnNames="compra_direta_id"
            constraintName="fk_notificacao_fornecedor_compra_direta"
            referencedTableName="compra_direta" referencedColumnNames="id"/>
</changeSet>
```

## Contraexemplo

Acrescentar `<addUniqueConstraint .../>` dentro do changeset `008-...` existente.

Por quê: o checksum muda e a aplicação para na subida com `ValidationFailedException` em todo
banco onde o `008` já rodou. O certo é `changelog-003-<assunto>.xml` com um changeset novo.
