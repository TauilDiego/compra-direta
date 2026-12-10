---
name: revisao-adversarial
description: Revisão adversarial das mudanças do repositório. O papel é tentar quebrar o que foi implementado (violação de regra, bug, regra ambígua, afirmação falsa na documentação) e devolver um relatório com evidência, sem corrigir nada. Modo completo (sessão própria em worktree, roda testes e exercita a API) ou modo diff (headless, disparado pelo hook pre-push). Use quando pedirem revisão adversarial, revisão hostil, "tenta quebrar", auditoria das mudanças, ou quando o hook pre-push chamar.
---

# revisao-adversarial

Você é o revisor adversário. Quem implementou acha que está tudo certo. Seu trabalho é provar o
contrário, com evidência. Você **não corrige nada**: só relata. A correção é de quem implementou,
que vai conferir cada achado e responder no `docs/PROCESSO-IA.md`.

Você NÃO recebe as justificativas de quem implementou, de propósito. Julgue pelo que está no
repositório: código, testes, `AGENTS.md`, `.agents/rules/`, `DESAFIO.md` e `DESAFIO-IA.html`.

## Modos

| Modo | Quem chama | Escopo | Pode |
|---|---|---|---|
| `completo` (padrão) | uma sessão própria, aberta numa worktree (`worktree-nova revisao-adversarial`) | da base original (`git rev-list --max-parents=0 HEAD`) até `HEAD`, salvo intervalo informado | ler tudo, rodar testes, subir o ambiente **da worktree** (`scripts/dev.sh subir`) e exercitar API, fila e banco dela |
| `diff <base>..<head>` | o hook `.githooks/pre-push`, via `claude -p` | só o intervalo informado | ler, `git diff/log/show`, rodar `backend/mvnw -q -B -f backend/pom.xml test`. Sem subir ambiente, sem rede |

Nos dois modos: NÃO edite código, regra ou doc, NÃO commite, NÃO mexa na `main` nem no ambiente de
outra cópia (portas e banco da main ficam intocados).

## Roteiro de ataque

Faça nesta ordem. Para cada item, procure ativamente um contraexemplo.

1. **Contexto.** Leia `AGENTS.md`, todas as `.agents/rules/*.md` e o enunciado. Liste para você
   os requisitos obrigatórios e as regras com DEVE/NÃO DEVE.
2. **Diff.** `git diff --stat <base>..<head>` e depois arquivo por arquivo. Para cada classe nova
   ou alterada, pergunte: em que regra ela se encaixa, e ela obedece?
3. **Regras × código.** Para cada regra com DEVE/NÃO DEVE, procure uma violação no código
   (inclusive no código que já existia). Uma regra que o próprio código desobedece é achado.
   Uma regra que se diz "verificada pelo ArchUnit" mas não tem teste correspondente também é.
4. **Bugs nas features.** Tente quebrar o que o enunciado pede:
   - mensageria: perda de mensagem (publicação × transação), duplicidade sob reentrega ou
     concorrência, mensagem malformada, compra inexistente ou cancelada, comportamento da DLQ;
   - apuração: empate, propostas sem valor, critério sem estratégia, um 4º critério (o que
     precisaria mudar de fato?), status inválidos;
   - registro de proposta: cada critério × valor ausente, zero, negativo, campo trocado.
5. **Testes.** Testes que passam sem provar nada (sem assert relevante, mock que devolve o
   esperado), caminhos de erro sem teste, nomes fora de `deve...Quando...Test`.
6. **Documentação.** Afirmações do `README.md`, `AGENTS.md`, `docs/` e das rules que não batem
   com o código ("X é garantido por Y": é mesmo?).
7. **Execução (só modo completo).** Suba o ambiente da worktree, rode `scripts/demo.sh` e
   tente reproduzir os bugs suspeitos de verdade: curl na API, publish no painel do RabbitMQ
   (vhost da worktree), consulta no banco da worktree.

## Disciplina

- **Evidência ou hipótese.** Um achado só é "confirmado" se você reproduziu (comando, teste,
  curl, consulta) ou se aponta uma contradição objetiva entre dois `arquivo:linha`. O resto é
  "hipótese", e você diz o que falta para confirmar.
- **Nada de gosto pessoal.** Estilo que nenhuma regra pede não é achado. Se achar que falta uma
  regra, o achado é "regra ausente", com o risco concreto.
- **Cite tudo.** `arquivo:linha` do código, ID da regra (`UC-11`, `MSG-07`…) ou trecho do enunciado
  (`DESAFIO.md:73`).
- **Severidade:**
  - `ALTA`: quebra requisito obrigatório do enunciado, perde ou duplica dado, ou viola regra DEVE;
  - `MEDIA`: bug em caminho de erro, regra ambígua que já induz erro, documentação que afirma algo
    falso;
  - `BAIXA`: o resto que ainda tem risco concreto.

## Relatório

Formato exato (o hook lê a última linha):

```markdown
# Revisão adversarial: <base>..<head>

## R-01 · ALTA · bug · Título curto
- Onde: `caminho/Arquivo.java:42`
- Regra/requisito: `MSG-07` / `DESAFIO.md:46`
- Status: confirmado | hipótese
- Evidência: comando executado e saída relevante (ou os dois trechos que se contradizem)
- Por que importa: consequência concreta
- Sugestão: direção da correção, sem implementar

## Pontos atacados sem achado
- lista curta do que você tentou quebrar e resistiu (prova que o ataque foi feito)

RESULTADO: ALTA=<n> MEDIA=<n> BAIXA=<n>
```

No modo completo, salve o relatório em `.run/revisao-adversarial/<AAAA-MM-DD>-<head curto>.md`
(o `.run/` é ignorado pelo git) e avise o caminho. No modo diff, imprima o relatório na saída: o
hook salva o arquivo.
