# ADR-014: Testes rápidos na suíte, evidência contra a infraestrutura real

| Campo | Valor |
|---|---|
| **Status** | Aceita |
| **Data** | 26/07/2026; coleta automatizada em 29/12/2026 |
| **Decisor** | Felipe Dias Mac Dowell |

## Contexto

A suíte precisa rodar em qualquer máquina, sem Docker. Mas um caminho feliz com `200` pode esconder autorização errada ou
contrato de erro quebrado, e um repositório simulado aceita consulta que o banco recusa.

## Decisão

A verificação tem duas partes.

**Suíte, a cada mudança** (393 testes):
- service com Mockito, incluindo os casos de recusa;
- controller com `@WebMvcTest` e o `SecurityConfig` real, para provar a autorização;
- 36 regras de arquitetura.

**Coleta de evidências, ao fechar uma fase:** um script executa os cenários contra a API com PostgreSQL, MinIO e Mailpit.
Ele cobre cada par **(endpoint, retorno)**, inclusive os de erro, e falha se um retorno declarado no OpenAPI ficar sem
cenário. São 251 cenários na Fase 2.

Mudou consulta, mapeamento JPA, cascata ou migration, o endpoint é exercitado com a infraestrutura no ar.

## Alternativas descartadas

- **Só testes com objetos simulados.** Três defeitos passaram por eles e só apareceram no banco real.
- **Testcontainers na suíte.**† Fecharia a lacuna, ao custo de exigir Docker e aumentar o tempo da suíte.
- **Evidência por endpoint.** Um `200` não prova os outros retornos.

## Consequências

**Ganhos**
- A suíte leva cerca de dois minutos e não depende de nada externo.
- Cada retorno do contrato tem uma transcrição guardada.

**Custos**
- **A coleta só acontece quando alguém a executa**, e exige banco vazio.
- **Não há CI.** Nada impede um *merge* com a suíte vermelha.
- Sem teste de carga nem envio por SMTP externo.

**Ações**
- Criar o CI com a suíte e, depois, com a coleta ou Testcontainers.

## Fontes

- [Evidências da Fase 2](../evidencias/fase-2/000-resumo.md) e [`coletar.py`](../evidencias/fase-2/coletar.py)
- [relatório da Fase 1](../relatorios/relatorio-corretoria-v1_0.md), "Decisões Técnicas"; [relatório da Fase 2](../relatorios/relatorio-corretoria-v2_0.md), "Verificação" e "Limitações"

## Histórico

- **30/12/2026:** registrada como Aceita, a partir do código e dos relatórios.
