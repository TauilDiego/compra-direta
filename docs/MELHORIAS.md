# Oportunidades de melhoria

Levantadas durante o desafio. **Implementadas** já estão no código, com commit próprio.
**Propostas** dependem de decisão: mexem em regra de negócio, adicionam dependência ou mudam a
arquitetura.

## Implementadas

| Melhoria | Por quê | Onde |
|---|---|---|
| `package-lock.json` apontando para o npm público | as 830 dependências apontavam para um Nexus interno por http; fora da rede de origem o frontend não instalava | `fix(frontend)` |
| Versões fixadas no `mise.toml` | Java 17 do projeto mesmo com JDK 21 no sistema; Maven, Node e jq iguais para todos | `mise.toml` |
| Maven Wrapper | rodar testes e backend só com Java 17, sem Maven instalado | `backend/mvnw` |
| Regras executáveis (ArchUnit) | camadas, DI, use cases, portas, estratégias e nome de teste viram teste que falha | `ArquiteturaTest`, `ConvencaoDeTestesTest` |
| Constraint única em `notificacao_fornecedor` | o check `existePor...` sozinho deixa duplicar sob entregas concorrentes | `changelog-003` |
| Validação da proposta pela estratégia do critério | o registro de proposta escolhia por `if` qual valor exigir. Agora cada critério valida a proposta e apura o vencedor numa classe só, com as mesmas mensagens e sem `if` no use case, e um critério sem estratégia é recusado (422) em vez de cair num ramo esquecido | `refactor(proposta)` |
| Notificação só para compra que ainda aceita proposta | a mensagem pode esperar na fila enquanto a compra é cancelada ou homologada, e os fornecedores eram "convidados" para uma compra encerrada. O use case do consumidor agora confere o status atual (`PUBLICADA` ou `EM_JULGAMENTO`) e descarta a mensagem obsoleta com log, sem retry nem DLQ (MSG-12) | `fix(notificacao)` |
| Teste de integração da fila | a fila só era testada em pedaços, com mocks. Agora uma mensagem real passa pelo RabbitMQ: entrega e conversão JSON, mensagem repetida sem duplicar, e falha com 3 tentativas até a DLQ. Sem broker é pulado; com ele, usa filas próprias, que apaga no fim. Sem dependência nova e sem banco | `test(notificacao)`, `FilaNotificacaoIntegracaoTest` |
| Notificações aparecem sozinhas na tela | a tela buscava as notificações logo depois de publicar, antes de o consumidor da fila terminar de gravá-las, e podia mostrar lista incompleta até recarregar a página. Agora busca a cada segundo até todos os convidados terem a sua, por no máximo 15 segundos | `CompraDiretaDetalhe.vue` |
| Interface redesenhada | filtros por situação com contagem e busca na lista; andamento, vencedor em destaque e convidados com a situação da notificação no detalhe. Mesmo Vuetify, sem dependência nova | `frontend/src` |
| Hooks de git versionados | testes antes de cada commit no backend, formato de mensagem do FT-05 e revisão adversarial por IA antes do push, sem dependência nova (hooks nativos em vez de husky) | `.githooks/` |
| Demo com datas relativas | a carga original tem prazo de proposta vencido (10/2026); a demo cria tudo pela API com prazo futuro | `scripts/demo.sh` |
| Ambiente isolado por worktree | várias frentes em paralelo sem dividir banco, fila e portas | `scripts/dev.sh` |
| `docker-compose` com nome de projeto fixo | sem isso o compose usa o nome da pasta e duplica containers em outra cópia | `docker-compose.yml` |

## Propostas

### Alto valor

1. **Transactional outbox.** Hoje a compra é salva como `PUBLICADA` e depois a mensagem é publicada.
   Se o broker falhar entre os dois, a compra fica publicada sem notificação (e a API responde 500
   com o status já gravado). Com outbox, o evento é gravado na mesma transação da compra, e um
   publicador o envia depois, com retentativa.
2. **Número da compra sem corrida.** `gerarNumero` faz `contarPorAno + 1`. Duas criações
   simultâneas geram o mesmo número e a segunda falha na constraint única (500). Uma sequence por
   ano no banco, ou uma tabela de sequencial com lock, resolve.

### Médio valor

3. **Publisher confirms + `mandatory`.** Detectar mensagem não roteada ou não confirmada pelo
   broker, em vez de assumir sucesso no `convertAndSend`.
4. **Testes de integração com banco**, com Testcontainers (Postgres real): changesets, consultas
   JPA, a constraint única da notificação e o fluxo da API ao registro gravado. A fila já tem teste
   no broker do `docker compose`; subir também o RabbitMQ pelo Testcontainers evitaria que ele seja
   pulado onde não há broker. *Adiciona dependência.*
5. **`Clock` injetável.** `LocalDate.now()`/`LocalDateTime.now()` no domínio tornam testes de
   prazo dependentes do relógio. Injetar um `Clock` (pela factory) deixa isso determinístico.
6. **Reprocessar a DLQ.** Hoje a mensagem fica parada na `.dlq`. Um endpoint ou rotina de
   reenvio (ou um *shovel*) fecharia o ciclo de erro.

### A esclarecer com o negócio

7. **Empate na apuração:** adotado "vence a proposta enviada primeiro". Na prática de compras
   públicas o desempate pode ser outro (ex.: sorteio, preferência ME/EPP).
8. **`EM_JULGAMENTO`** existe no enum e é aceito como `PUBLICADA`, mas nenhum fluxo leva até ele.
   Ou ganha uma transição (ex.: ao passar a data limite de propostas), ou sai do enum.
9. **`StatusNotificacao.FALHA`** nunca é usado. Faria sentido se houvesse um envio real (e-mail)
    que pudesse falhar. Hoje a notificação é o registro.
