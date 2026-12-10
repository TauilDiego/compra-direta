# Fluxo de trabalho

Escopo: toda tarefa neste repositório, de código, doc ou infra.
Leia quando: sempre, antes de começar.

## Regras

- **FT-01 · Plano antes de código.** Feature ou mudança com mais de um arquivo DEVE começar por um
  plano curto (classes e arquivos que vão nascer ou mudar, testes, riscos), e o código só começa
  depois do OK do dono. Correção pontual de um arquivo dispensa o plano.
- **FT-02 · Pronto só com evidência.** O relato final DEVE trazer a saída que prova o resultado:
  total do `mvn test`, resposta do `curl`, estado da fila. "Deve funcionar" NÃO é evidência.
  Ver "Definição de pronto" no `AGENTS.md`.
- **FT-03 · Diagnóstico antes de correção.** Bug DEVE ser explicado pela causa raiz, com o log ou a
  linha que a mostra, antes da correção. NÃO DEVE ser "resolvido" por contorno: `catch` que engole
  a exceção, retry cego, `@Transactional` ou `Thread.sleep` "para ver se resolve".
- **FT-04 · Erro da IA vira regra.** Quando a IA errar um padrão e a correção revelar uma regra que
  faltava ou estava ambígua, a regra DEVE ser criada ou ajustada **no mesmo commit** da correção, e
  o caso registrado em `docs/PROCESSO-IA.md`.
- **FT-05 · Git.** Commits pequenos, em português, no formato `tipo(escopo): resumo`, como no
  histórico: `chore: ...`, `fix(frontend): ...`, `feat(apuracao): ...`. A IA NÃO DEVE dar push,
  reescrever histórico (`--amend` ou `rebase` em commit já compartilhado), mergear na `main` nem
  apagar branch sem OK do dono. Os hooks de `.githooks/` (testes, formato da mensagem, revisão
  adversarial) NÃO DEVEM ser contornados com `--no-verify` ou `REVISAO_*=0` sem OK do dono: hook
  bloqueando é sinal para investigar (FT-03), não obstáculo.
- **FT-06 · Uma frente por worktree.** Trabalho paralelo ou fora do escopo atual DEVE ir para uma
  worktree própria (skill `worktree-nova`), nunca para a cópia de outra frente.
- **FT-07 · Ambiente isolado.** Ferramentas só via `mise.toml`, infraestrutura só via
  `docker compose`. NÃO DEVE usar `sudo` nem instalar nada globalmente.
- **FT-08 · Escopo mínimo.** NÃO DEVE refatorar, renomear ou reformatar código fora do escopo da
  tarefa. Melhoria vista de passagem vira sugestão no relato, não alteração. Exceção: o que uma
  regra exige como parte da tarefa (ex.: mover um DTO para `dto/` por UC-12) é escopo, não
  refatoração.
- **FT-09 · Comunicação.** Relato curto, em português, em linguagem direta: o que mudou, a
  evidência e o que ficou em aberto. Ao rodar algo demorado ou que altere estado (banco, fila,
  processos), diga antes o que vai fazer. Ao dizer que algo "foi pedido" (enunciado, issue, dono),
  cite o trecho (`arquivo:linha`). Observação sua é observação, não requisito. Afirmação sobre
  comportamento (o que "aconteceria" sem a mudança, o que um teste "garante", o que "não muda")
  DEVE ser conferida no fluxo inteiro, da API ao banco, e não só no método alterado.

## Exemplo correto

Pedido: "apurar vencedor por critério". Plano enviado antes do código:

```
Classes novas: ICriterioJulgamentoStrategy + 3 implementações + resolvedor (domain/usecase/extended/...)
Muda: ApurarVencedorCompraDiretaUseCase, ExtendedUseCaseFactory, CompraDiretaUseCaseFactory
Testes: 1 por estratégia, resolvedor, use case (homologa, sem propostas, status inválido)
Risco: empate de propostas, regra não definida no enunciado → proposta: a primeira enviada vence
```

## Contraexemplo

> "Implementei a feature, deve estar funcionando."

Viola FT-01 (sem plano aprovado) e FT-02 (sem evidência). O dono não tem como revisar o que não
foi mostrado.
