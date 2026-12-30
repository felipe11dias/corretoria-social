# ADR-006: Erros em ProblemDetail, diferenciados pelo `type`

| Campo | Valor |
|---|---|
| **Status** | Aceita |
| **Data** | 25/07/2026 |
| **Decisor** | Felipe Dias Mac Dowell |

## Contexto

Erros diferentes compartilham o mesmo status. Há sete motivos para `400` e três para `403`, e cada um pede uma reação
diferente da tela. O texto da mensagem não serve de chave, porque pode mudar.

## Decisão

Toda resposta de erro segue **ProblemDetail (RFC 7807)**, montada em um lugar só, o `GlobalExceptionHandler`.

- O service lança exceção de domínio e não conhece status HTTP.
- O campo **`type` é contrato publicado**: os 15 existentes não mudam. Um novo só nasce quando o cliente precisa reagir
  de outra forma.
- Erro de validação traz o mapa `errors`, por campo.
- Erro inesperado devolve mensagem genérica. A causa vai para o log.
- Login inexistente e senha errada têm a mesma resposta.

## Alternativas descartadas

- **Formato próprio de erro.** O Spring já oferece o padrão.
- **Tratar exceção em cada controller.** Os formatos divergiriam com o tempo.

## Consequências

**Ganhos**
- O cliente decide pelo `type`, sem ler texto.
- Nome de tabela, SQL e caminho de arquivo não vazam na resposta.

**Custos**
- O prefixo do `type` vem de `PROBLEM_BASE_URI`. Mudá-lo depois de ter clientes quebra o contrato.
- As páginas dos endereços de `type` não existem: hoje são só identificadores.

## Fontes

- [`GlobalExceptionHandler`](../../src/main/java/com/corretoria/exception/GlobalExceptionHandler.java) e [`ProblemType`](../../src/main/java/com/corretoria/exception/ProblemType.java)
- [RFC 7807](https://www.rfc-editor.org/rfc/rfc7807)
- [relatório da Fase 1](../relatorios/relatorio-corretoria-v1_0.md), "Decisões Técnicas"

## Histórico

- **30/12/2026:** registrada como Aceita, a partir do código e dos relatórios.
