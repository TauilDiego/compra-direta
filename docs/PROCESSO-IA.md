# Processo com IA

Registro do desenvolvimento assistido por IA (Claude Code): os principais pedidos, onde a IA
errou, como o erro foi percebido e qual regra nasceu dele (FT-04).

## 1. Levantamento antes do contexto

**Pedido:** analisar o desafio e o código antes de escrever qualquer regra.

**Como:** leitura dos use cases, factories, data providers, entidades, changelogs e testes
existentes. Cada fato que virou regra foi conferido no código (ex.: `grep` confirmando que nenhum
arquivo do `domain` importa `org.springframework` e que `jakarta.persistence` só aparece em
`domain/entity`).

**O que o levantamento corrigiu:**
- O enunciado diz "domínio livre de framework", mas as entidades do domínio usam JPA. A regra
  descreve o projeto como ele é (ARQ-04: JPA permitido **só** em `domain/entity`) em vez de
  repetir a frase do enunciado.
- O `application.yml` sugere "veja o padrão usado em outras configurações" para
  `@ConfigurationProperties`, mas não existe nenhuma no projeto. Isso entrou como **decisão**
  (`mensageria.md`, MSG-04), não como padrão existente.
- O `CriarCompraDiretaUseCaseTest` mocka o extended use case, não só as portas. Por isso a regra
  de testes (TST-05) diz "mockar as dependências injetadas", e não "só as portas".
- As compras da carga inicial têm prazo de proposta vencido (10/2026), o que motivou PER-08 e a
  skill `preparar-demo`.

## 2. Regras executáveis

**Pedido:** transformar as regras de arquitetura em teste.

**Como:** `ArquiteturaTest` e `ConvencaoDeTestesTest` (ArchUnit), cada regra citando o ID da rule
no `because`. Validação em dois sentidos:
- passam no código original (prova de que descrevem o projeto real);
- falham com uma violação injetada de propósito: um `@Service` no `PublicarCompraDiretaUseCase`
  disparou ARQ-03 e DI-01, com a mensagem apontando o arquivo de regra.

## 3. Erro da IA: script de ambiente "travando"

**Pedido:** script único para subir o ambiente da main ou de qualquer worktree.

**Erro:** a primeira versão de `scripts/dev.sh subir` subia backend e frontend, mas o comando
nunca retornava quando a saída passava por um pipe (`scripts/dev.sh subir | tail`). Ficou
pendurado até estourar o timeout de 10 minutos.

**Como foi percebido:** em vez de aumentar o timeout ou matar e tentar de novo, o diagnóstico
olhou a árvore de processos (`ps --forest`): os servidores estavam no ar (logs com `Started`), e
sobravam processos `bash scripts/dev.sh subir` órfãos.

**Causa raiz:** `( cd dir && setsid nohup cmd >log & )` coloca em background a *lista*
`cd && setsid…`. Um bash intermediário fica esperando o comando e herda o stdout original (o
pipe). O leitor do pipe nunca recebe EOF.

**Correção:** `(cd dir && exec setsid nohup cmd) </dev/null >log 2>&1 &`. Redireciona o subshell
inteiro, e o `exec` elimina o bash intermediário. Reexecutado com pipe: retorna em ~14 s.

**Regra que nasceu:** seção "Armadilhas" da skill `subir-ambiente`, com o porquê, e o comentário
no próprio `scripts/dev.sh`.

## 4. Teste às cegas das regras

**Pedido:** validar se uma IA *sem nenhum contexto da conversa* segue o projeto só com o
`AGENTS.md`.

**Como:** worktree isolada criada com `scripts/dev.sh worktree-nova teste-cego` (banco, vhost e
portas próprios). Um agente novo recebeu só o caminho da worktree, a instrução "leia o
`AGENTS.md` e siga" e a tarefa `GET /api/fornecedores/{id}` com teste. A branch
`feat/teste-cego` foi mantida como evidência (não mergeada).

**Resultado, conferido no diff e não só no relato:** o código saiu no padrão. Pacote por ação,
`@Builder`, `executar`, `orElseThrow(RecursoNaoEncontradoException)`, bean em
`DominioUseCaseFactory`, controller fino, teste `deve...Quando...Test` com AAA, commit
`feat(fornecedor): ...`. Ele aplicou a UC-12 sozinho (moveu `FornecedorOutput` para
`fornecedor/dto/`), subiu o backend da worktree na `:8090` em paralelo à main na `:8080` e
derrubou só o dela. 31 testes passando, curl com 200 e 404.

**O que o teste revelou nas regras** (ajustadas no mesmo commit deste registro):

| Ambiguidade apontada | Ajuste |
|---|---|
| ARQ-06 só previa `@RequestBody` + setter; um GET por id não tem corpo | ARQ-06 segue a assinatura do use case: `Long id` → `@PathVariable` direto |
| UC-05 dava o modelo "não encontrada", sem dizer como concordar o gênero | modelo "não encontrado(a)", com exemplos dos dois gêneros |
| FT-08 (escopo mínimo) parecia conflitar com UC-12 (mover DTO) | FT-08 ganhou a exceção explícita: o que uma regra exige é escopo |
| Nenhuma regra dizia se controller tem teste | TST-11: controller não tem teste unitário; HTTP é verificado por curl |
| `AGENTS.md` mostrava `mvn ...` sem dizer "via mise" nem "em worktree use o script" | nota nos Comandos |

## 5. Feature 2 (Strategy)

**Pedido:** apurar o vencedor por critério sem `if`/`switch` no use case.

**Decisões:** a interface `apurar(List<Proposta>) → Proposta | NegocioException` acomoda as duas
naturezas: comparar (menor preço, maior desconto, com base abstrata comum) e validar
(inexigibilidade: exatamente 1 proposta). Um resolvedor indexa as estratégias por critério e é
montado na factory com a `List` de todas, então a estratégia de um critério novo é classe +
`@Bean`, sem mexer no use case de apuração (o critério ainda precisa entrar no enum, na validação da
modalidade e no frontend). O empate não está no enunciado, e a regra adotada (vence a proposta enviada primeiro) ficou registrada como
ponto a validar com o negócio.

**Regra que nasceu:** a parte verificável da UC-11 virou teste no `ArquiteturaTest`: nenhum use
case pode depender de uma estratégia concreta, e a regra foi provada com uma violação injetada. O
teste não detecta um `if` de critério; isso continua sendo assunto de revisão.

**Evidência:** 51 testes; pela API, as 3 compras da demo homologadas com o vencedor esperado e 422
na compra sem propostas.

## 6. Feature 1 (RabbitMQ) e um falso alarme diagnosticado

**Pedido:** notificar fornecedores na publicação, estritamente via fila, com DLQ e idempotência.

**Evidência real no broker:** topologia criada pelo código (fila com `x-dead-letter-*`); uma
notificação por convidado; a mesma mensagem republicada duas vezes pelo painel não duplicou nada
(log: "0 registradas, 3 já existentes"); mensagem de compra inexistente retentada e enviada à DLQ.

**Falso alarme:** logo após publicar a mensagem inválida, o painel mostrava a mensagem na fila
principal e a DLQ vazia. Isso parecia DLQ mal configurada. Em vez de mexer em
`default-requeue-rejected` ou nos argumentos da fila (FT-03), a investigação foi ao log e aos
contadores de novo: a leitura tinha caído na janela de retry (1 s + 2 s) e no intervalo de
amostragem do painel (~5 s). Segundos depois: fila principal 0, DLQ 1, e
`RejectAndDontRequeueRecoverer: Retries exhausted` no log. Não houve correção. A janela de tempo
ficou documentada em "Verificação manual" da `mensageria.md`, para ninguém "consertar" o que está
certo.

## 7. Validação da proposta levada para a estratégia do critério

**Origem:** no levantamento, a IA notou que o `RegistrarPropostaUseCase` original escolhia por
`if/else if` de critério qual valor exigir da proposta. É o mesmo padrão que a Feature 2 eliminou
na apuração. Como mexer ali é alterar validação existente (está nos "Limites" do `AGENTS.md`), a
IA primeiro só registrou o trecho como exceção conhecida na UC-11 e como proposta no
`MELHORIAS.md`.

**Erro da IA:** ao apresentar a proposta, a IA disse que esse era "o padrão que o desafio pediu
para eliminar". Conferido no enunciado, o requisito de Strategy é só da apuração
(`DESAFIO.md:73-75` e `:101`), e o registro de proposta não é citado. Implementar era um
diferencial (`DESAFIO.md:106`), não um requisito.

**Regra que nasceu:** FT-09 ganhou "ao dizer que algo foi pedido, cite o trecho; observação sua
é observação, não requisito".

**Decisão do dono:** implementar, sem criar uma segunda família de estratégias. A estratégia
passou a representar o critério inteiro (`ICriterioJulgamentoStrategy` com `validarProposta` e
`apurarVencedor`), e a UC-11 perdeu a exceção.

**Evidência de que o comportamento não mudou:** antes da mudança, um script enviou à API 12
propostas, válidas e inválidas, nos 3 critérios (valor ausente, zero, negativo, campo trocado,
prazo ausente). Depois da mudança, o mesmo script deu saída idêntica (HTTP e mensagem, `diff`
vazio). Testes: 70 (7 novos de validação nas estratégias). A regra UC-11 do `ArquiteturaTest` (use
case não depende de estratégia concreta) foi provada de novo com uma violação injetada no
`RegistrarPropostaUseCase`.

## 8. Erro da IA: justificativa exagerada no refactor da validação de proposta

**Pedido:** o mesmo da seção 7, levar a validação da proposta para a estratégia do critério.

**Erro da IA:** para justificar o refactor, a IA afirmou no código, nas rules, no `MELHORIAS.md` e
no README que, com o `if` antigo, um 4º critério "entraria sem validação", e que um critério novo
seria só "uma classe e um `@Bean`". As duas frases olhavam só o método alterado. No fluxo inteiro,
a criação da compra já barraria o critério: `ValidarRegrasCompraDiretaExtendedUseCaseImpl` só
aceita os 3 critérios atuais por modalidade, e o frontend também fixa a lista. Na mesma linha, a
documentação dava a entender que o `ArquiteturaTest` garantia a ausência de `if` de critério,
quando ele só impede o use case de depender de uma estratégia concreta.

**Como foi percebido:** duas revisões independentes pegaram o mesmo erro. Primeiro a revisão
adversarial disparada pelo hook `pre-push` (achado R-01, e R-02 para o ArchUnit). Depois, uma
avaliação externa independente chegou à mesma conclusão. Duas leituras sem o viés de quem
escreveu o código convergindo no mesmo ponto é o valor de ter revisão adversarial: a IA que
implementa tende a confirmar a própria justificativa.

**Correção:** o refactor continua valendo pelos motivos corretos: um lugar só por critério para
validar a proposta e apurar o vencedor, sem `if` no use case, e um critério sem estratégia recusado
com 422 pelo resolvedor em vez de cair num ramo esquecido. Comentários, rules (`use-case.md`) e
README foram alinhados a isso, e a receita de critério novo passou a listar tudo o que ele exige:
enum, estratégia com `@Bean`, validação da modalidade e frontend, e, se o critério disputar um
valor novo, campo na proposta e changeset. A promessa que fica é que a apuração não muda, que é o que
o enunciado pede (`DESAFIO.md:101-102`).

**O mesmo erro, de novo, no PR da correção:** a revisão do `pre-push` sobre o próprio PR de
documentação achou mais três frases do mesmo tipo: "a mensagem leva só o id" (leva id, número e
data), o "reforço da FT-09" anunciado aqui sem ter sido escrito na regra, e "o registro de proposta
não muda" sem a ressalva do valor novo. As três foram corrigidas antes do merge.

**Regra que nasceu:** reforço da FT-09 em vez de regra nova. Afirmação sobre comportamento (o que
"aconteceria" sem a mudança, o que um teste "garante") é conferida no fluxo inteiro, de ponta a
ponta pela API, e não só no método alterado, do mesmo jeito que um "foi pedido" exige o trecho
citado.

**Outros achados da mesma avaliação externa,** corrigidos cada um em sua branch:
- o hook `pre-commit` escondia erro de compilação: bloqueava sem mensagem, por causa do `set -e`
  com `grep` sem casamento (`fix(hooks): pre-commit mostra erro de compilação`);
- a notificação ignorava o status da compra e notificava compra já cancelada ou homologada; nasceu
  a MSG-12 em `mensageria.md` (`fix(notificacao): não notifica compra que já não aceita proposta`);
- o `demo.sh`/`dev.sh` podia zerar o banco da main numa worktree criada sem a skill
  (`fix(scripts): recusa worktree criada sem .env.worktree`).
