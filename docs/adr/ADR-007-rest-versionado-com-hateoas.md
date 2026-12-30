# ADR-007: REST versionado na rota, com listas em HATEOAS

| Campo | Valor |
|---|---|
| **Status** | Aceita |
| **Data** | 25/07/2026; formato único das listas em 30/12/2026 |
| **Decisor** | Felipe Dias Mac Dowell |

## Contexto

O contrato precisa evoluir sem quebrar quem já usa a API. Até a versão de 29/12/2026, dez listas devolviam a página no
formato interno do Spring, que não tem garantia de estabilidade, e as demais usavam HATEOAS. O cliente tratava os dois.

## Decisão

- A versão fica **na rota**: `/api/v1`. Recursos no plural e em `kebab-case`; JSON em `camelCase`.
- Respostas trazem links com Spring HATEOAS.
- **Toda lista paginada é `PagedModel`**: itens em `_embedded`, navegação em `_links` e contagem em `page`. Uma regra de
  ArchUnit recusa controller que devolva `Page`.
- Vínculos e avaliações usam `PUT` e `DELETE` idempotentes. Repetir a chamada depois de uma falha de rede não duplica nada.
- O contrato é gerado do código em `/v3/api-docs`, com Swagger em `/swagger-ui.html`.

## Alternativas descartadas

- **Manter os dois formatos de página.** O próprio Spring avisa que o formato interno pode mudar.

## Consequências

**Ganhos**
- Um só formato de lista em toda a API.
- O link `status` da proposta diz se ela ainda aceita decisão.

**Custos**
- Lista vazia vem **sem** `_embedded`: o cliente precisa prever a ausência.
- A unificação quebrou quem lia `content` nas dez listas.
- O OpenAPI não marca os campos obrigatórios das respostas.

**Ações**
- Marcar os campos obrigatórios nos VOs de resposta, pedido pelo frontend.
- Atualizar no frontend a descrição das duas formas de página.

## Fontes

- [`PagedListFormatTest`](../../src/test/java/com/corretoria/controller/PagedListFormatTest.java) e
  [`controller`](../../src/main/java/com/corretoria/controller)
- [relatório da Fase 1](../relatorios/relatorio-corretoria-v1_0.md), "Decisões Técnicas"; [relatório da Fase 2](../relatorios/relatorio-corretoria-v2_0.md), "Defeitos encontrados"

## Histórico

- **30/12/2026:** registrada como Aceita, a partir do código e dos relatórios.
