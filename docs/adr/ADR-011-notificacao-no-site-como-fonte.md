# ADR-011: A notificação no site é a fonte de verdade

| Campo | Valor |
|---|---|
| **Status** | Aceita |
| **Data** | 31/07/2026 |
| **Decisor** | Felipe Dias Mac Dowell |

## Contexto

A plataforma avisa sobre propostas, mensagens, buscas compatíveis, avaliações e denúncias. O e-mail depende de um
servidor externo, que pode falhar. Uma proposta não pode ser desfeita porque o e-mail não saiu.

## Decisão

- Todo aviso é **gravado no banco** e lido em `GET /notifications`.
- O e-mail é complementar. **Falha de envio vira `warn` no log** e não desfaz a operação.
- A notificação guarda o tipo, os ids de destino e os dados citados. Se o recurso for apagado, o texto permanece.
- Só o destinatário lê a própria notificação. Nem o administrador vê a de outra pessoa.
- O envio passa pela porta `MailService`. O Mailpit recebe tudo em desenvolvimento.

## Alternativas descartadas

- **Só no site.** Quem não entra todo dia perderia a proposta.
- **Só e-mail, sem registro.** O aviso se perderia junto com a falha de envio.
- **Avisos em tempo real por WebSocket.**† A consulta periódica atende o uso atual.

## Consequências

**Ganhos**
- O aviso existe mesmo com o servidor de e-mail fora do ar.
- O site abre direto o recurso do aviso.

**Custos**
- Fora dos dois fluxos assíncronos ([ADR-010](ADR-010-eventos-internos-apos-o-commit.md)), o e-mail sai **durante a
  requisição e antes do commit**. Um servidor lento atrasa a resposta, e o e-mail pode sair mesmo que a gravação falhe
  em seguida.
- As esperas de conexão, leitura e escrita são limitadas a 5 segundos cada.
- E-mail que falhou não é reenviado.
- O cliente precisa consultar para saber de avisos novos.

**Ações**
- Tirar o envio de e-mail da requisição e deixá-lo para depois do commit.

## Fontes

- [`NotificationService`](../../src/main/java/com/corretoria/service/NotificationService.java) e [`SmtpMailService`](../../src/main/java/com/corretoria/service/SmtpMailService.java)
- [requisitos da Fase 2](../requisitos/requisitos-corretoria-v2_0.md), seção 11, decisão 15; [relatório da Fase 2](../relatorios/relatorio-corretoria-v2_0.md), "Decisões de implementação"

## Histórico

- **30/12/2026:** registrada como Aceita, a partir do código e dos relatórios.
