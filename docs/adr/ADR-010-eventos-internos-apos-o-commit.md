# ADR-010: Eventos internos, tratados após o commit em outra thread

| Campo | Valor |
|---|---|
| **Status** | Aceita |
| **Data** | 16/08/2026 |
| **Decisor** | Felipe Dias Mac Dowell |

## Contexto

Publicar um anúncio dispara a comparação com todas as buscas salvas ativas e o envio de avisos. O corretor não deve
esperar por isso. E, se a publicação falhar, ninguém pode ser avisado de um anúncio que não existe.

## Decisão

Usaremos os **eventos do próprio Spring**, dentro da aplicação, sem mensageria.

- O evento é um `record` que carrega **só o id**. Quem consome lê o estado gravado.
- O consumo é `AFTER_COMMIT`, em outra *thread* (`@Async`) e em transação própria.
- O executor é limitado: 2 a 4 *threads* e fila de 500. Com a fila cheia, a própria *thread* que pediu executa a tarefa.
- Hoje há dois eventos: `ListingPublishedEvent` e `PasswordRecoveryRequestedEvent`.

## Alternativas descartadas

- **Fazer tudo na requisição.** O corretor esperaria pelo trabalho de outros.
- **Executor padrão.** Tem fila sem limite: uma rajada consumiria a memória.
- **Kafka ou RabbitMQ.**† Entrega garantida, ao custo de mais um serviço para operar. O volume atual não pede.
- **Tabela de eventos pendentes (*outbox*).**† É o próximo passo natural se perder evento passar a importar.

## Consequências

**Ganhos**
- A publicação responde sem esperar a comparação.
- `ListingService` não sabe quem reage à publicação.

**Custos**
- **A fila fica na memória.** Se a aplicação parar, os eventos pendentes se perdem, sem nova tentativa.
- Só publicar dispara a comparação. Editar ou reativar um anúncio não avisa ninguém.
- As falhas aparecem só no log.

**Ações**
- Adotar *outbox* ou mensageria se a perda de avisos for inaceitável ou se outro sistema precisar dos eventos.

## Fontes

- [`AsyncConfig`](../../src/main/java/com/corretoria/config/AsyncConfig.java), [`event`](../../src/main/java/com/corretoria/event) e
  [`ListingMatchingService`](../../src/main/java/com/corretoria/service/ListingMatchingService.java)
- [relatório da Fase 2](../relatorios/relatorio-corretoria-v2_0.md), "Decisões de implementação"

## Histórico

- **30/12/2026:** registrada como Aceita, a partir do código e dos relatórios.
