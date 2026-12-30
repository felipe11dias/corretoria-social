# ADR-013: Pagamento confirmado pelo administrador

| Campo | Valor |
|---|---|
| **Status** | Aceita |
| **Data** | 29/12/2026 |
| **Decisor** | Felipe Dias Mac Dowell |

## Contexto

A plataforma recebe doações e vende destaque ao corretor. Os requisitos da Fase 2 deixavam monetização de fora, e ela
entrou depois dos cinco clusters. Integrar um provedor traz contrato, taxas e avisos automáticos de pagamento.

## Decisão

**A API registra o pedido, mas não movimenta dinheiro.**

- Doação e assinatura nascem `PENDING`, com a chave Pix e uma referência (`DOACAO-n` ou `PLANO-n`).
- A pessoa paga por fora. **O administrador confere o recebimento e confirma.**
- Há um pedido de assinatura pendente por corretor, garantido por índice único.
- Renovar antes do fim soma o período: o novo começa quando o atual termina.
- O destaque é visual e identificado. Não muda a ordem da busca nem dá permissão.
- `PaymentInstructionService` concentra a instrução, para que um provedor a substitua depois.

## Alternativas descartadas

- **Gateway de pagamento agora.**† Automatiza a conferência, mas pede conta, contrato e tratamento de estorno.
- **Destaque que muda a ordem da busca.** Tornaria o resultado dependente de pagamento.

## Consequências

**Ganhos**
- Nenhum dado de cartão ou conta passa pela API.
- Doação e plano funcionam sem depender de terceiros.

**Custos**
- A ativação espera uma pessoa conferir.
- A conferência compara valor e referência à mão, com risco de erro.
- Sem `PAYMENT_PIX_KEY`, o pedido sai sem instrução de pagamento.
- Preço (49,90) e duração (30 dias) são valores de exemplo.

**Ações**
- Definir preço, duração e chave Pix antes de produção.
- Escolher um provedor quando o volume de conferências incomodar. Isso pede nova ADR.

## Fontes

- [`PaymentInstructionService`](../../src/main/java/com/corretoria/service/PaymentInstructionService.java) e
  [`RealtorSubscriptionService`](../../src/main/java/com/corretoria/service/RealtorSubscriptionService.java)
- [relatório da Fase 2](../relatorios/relatorio-corretoria-v2_0.md), "Decisões de implementação"

## Histórico

- **30/12/2026:** registrada como Aceita, a partir do código e dos relatórios.
