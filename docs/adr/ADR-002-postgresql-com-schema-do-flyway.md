# ADR-002: PostgreSQL, com o schema definido pelo Flyway

| Campo | Valor |
|---|---|
| **Status** | Aceita |
| **Data** | 25/07/2026 |
| **Decisor** | Felipe Dias Mac Dowell |

## Contexto

O domínio é relacional: usuários, papéis, anúncios, propostas e avaliações se ligam por chave, e várias regras são de
unicidade ou de faixa de valor. O schema precisa ser igual em toda máquina e mudar de forma rastreável.

## Decisão

Usaremos **PostgreSQL 16** como único banco. O schema muda **só por migration do Flyway**, e o Hibernate roda com
`ddl-auto: validate`: ele confere as entidades contra o banco e não cria nada.

- Migration aplicada não é editada. Correção é uma nova migration.
- Invariante importante também é `CHECK` ou `UNIQUE` no banco, com nome explícito (`ck_`, `uk_`, `fk_`, `idx_`).
- Consultas em JPQL. Não há consulta nativa.
- `open-in-view` desligado: o service carrega o que a resposta precisa.

## Alternativas descartadas

- **Hibernate gerar o schema.** Não deixa histórico, e o resultado depende da versão da biblioteca.

## Consequências

**Ganhos**
- A regra vale mesmo quando a aplicação erra. Dois pedidos simultâneos não criam duas avaliações do mesmo par.
- A aplicação não sobe com entidade e schema divergentes.

**Custos**
- Todo enum gravado tem um `CHECK`. Um valor novo exige migration, como a `V15` fez com os tipos de notificação.
- Os testes com repositório simulado não alcançam o banco. Três defeitos só apareceram no PostgreSQL real
  ([ADR-014](ADR-014-testes-e-evidencias.md)).
- Se o banco recusar uma gravação repetida e simultânea, a API responde `500`: esse erro não tem tradução própria.
- As migrations `V2` e `V3` criam usuários de demonstração em qualquer ambiente.

**Ações**
- Remover as contas de demonstração antes de produção, em nova migration.

## Fontes

- [Migrations](../../src/main/resources/db/migration) e [`application.yml`](../../src/main/resources/application.yml)
- [relatório da Fase 1](../relatorios/relatorio-corretoria-v1_0.md), "Decisões Técnicas"; [relatório da Fase 2](../relatorios/relatorio-corretoria-v2_0.md), "Defeitos encontrados"

## Histórico

- **30/12/2026:** registrada como Aceita, a partir do código e dos relatórios.
