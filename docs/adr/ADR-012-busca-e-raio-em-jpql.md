# ADR-012: Busca e raio em JPQL, sem extensão no banco

| Campo | Valor |
|---|---|
| **Status** | Aceita |
| **Data** | 16/08/2026 |
| **Decisor** | Felipe Dias Mac Dowell |

## Contexto

O catálogo filtra por tipo, preço, local, características do bem e distância de um ponto. A busca salva faz o caminho
inverso: dado um anúncio, encontra as buscas que o aceitam. Os requisitos previam consulta nativa ou uma extensão
geográfica do PostgreSQL.

## Decisão

- A busca é **uma consulta JPQL** com critérios opcionais. Critério nulo não filtra.
- A distância usa a **fórmula de Haversine** na própria consulta. No catálogo, uma faixa de latitude reduz antes as linhas
  a calcular.
- A busca salva usa a consulta espelhada, com o anúncio lido por junção.
- O texto é normalizado em Java, e o `lower` se aplica só à coluna. Isso evita a falha do PostgreSQL com parâmetro nulo.

## Alternativas descartadas

- **Consulta nativa.** O Hibernate não a confere, e ela prende o código ao banco.
- **Extensão `cube`/`earthdistance`.** Exige permissão para instalar extensão no banco.
- **PostGIS.**† Preciso e com índice espacial, mas pesado para "a tantos quilômetros daqui".

## Consequências

**Ganhos**
- O Hibernate valida a consulta quando a aplicação sobe.
- Um PostgreSQL comum basta.

**Custos**
- A fórmula não usa índice. A faixa de latitude tem um de apoio, mas ninguém mediu se o PostgreSQL o aproveita.
- Na busca salva não há essa faixa: cada publicação percorre as buscas ativas do mesmo tipo.
- A fórmula está repetida em duas consultas.
- **Não houve teste de carga.** O limite dessa solução não é conhecido.

**Ações**
- Medir com volume realista antes de produção. Se não atender, avaliar PostGIS em nova ADR.

## Fontes

- [`ListingRepository`](../../src/main/java/com/corretoria/repository/ListingRepository.java) e
  [`SavedSearchRepository`](../../src/main/java/com/corretoria/repository/SavedSearchRepository.java)
- [requisitos da Fase 2](../requisitos/requisitos-corretoria-v2_0.md), "O que ficou diferente do planejado"; [relatório da Fase 2](../relatorios/relatorio-corretoria-v2_0.md), "Decisões de implementação"

## Histórico

- **30/12/2026:** registrada como Aceita, a partir do código e dos relatórios.
