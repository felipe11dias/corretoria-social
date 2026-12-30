# ADR-005: Autorização por papel e posse, decidida antes do service

| Campo | Valor |
|---|---|
| **Status** | Aceita |
| **Data** | 25/07/2026 |
| **Decisor** | Felipe Dias Mac Dowell |

## Contexto

Todo recurso tem id numérico na rota. Sem conferir o dono, qualquer pessoa autenticada editaria o anúncio de outra
trocando o número. Um usuário também pode ser corretor e cliente ao mesmo tempo, então o papel sozinho não basta.

## Decisão

- **Identidade e posse vêm do token**, nunca do corpo da requisição.
- A regra fica no controller, em `@PreAuthorize`, com um bean por agregado: `@listingSecurity.isOwner(#id, authentication)`.
- Papéis ficam em **tabela associativa** e se acumulam. O autocadastro nunca concede `ROLE_ADMIN`.
- **Tudo exige token, salvo a lista explícita** de leituras públicas do `SecurityConfig`.
- Um anúncio fora do ar responde `404` a terceiros, como se não existisse. `403` confirmaria a existência.
- A direção de uma proposta sai da posse do anúncio, não do papel de quem chama.

## Alternativas descartadas

- **Papel em coluna única.** Não permite acumular papéis.
- **Receber o id do dono no corpo.** Quem chama poderia se passar por outro.

## Consequências

**Ganhos**
- A permissão de cada endpoint é legível no controller e testada com o `SecurityConfig` real.
- Uma rota nova nasce fechada.

**Custos**
- A verificação de posse faz consultas próprias antes do service.
- Para quem não é administrador, id inexistente em rota com posse responde `403`, e não `404`. É intencional, mas exige
  explicação a quem consome a API.
- Regras que dependem da situação do recurso, como quem aceita uma proposta, continuam no service.

## Fontes

- [`SecurityConfig`](../../src/main/java/com/corretoria/config/SecurityConfig.java) e beans em [`security`](../../src/main/java/com/corretoria/security)
- [relatório da Fase 1](../relatorios/relatorio-corretoria-v1_0.md), "Decisões Técnicas"; [relatório da Fase 2](../relatorios/relatorio-corretoria-v2_0.md), "Decisões de implementação"

## Histórico

- **30/12/2026:** registrada como Aceita, a partir do código e dos relatórios.
