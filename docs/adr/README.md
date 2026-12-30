# Decisões de arquitetura do backend (ADRs)

Cada arquivo registra uma decisão: o contexto, o que foi escolhido, o que ficou de fora e o preço. A visão do backend está
no [DAS do backend](../DAS/DAS-corretoria-backend.md), e a do produto inteiro, no
[DAS do sistema](../DAS/DAS-corretoria-sistema.md).

| ADR | Decisão | Status |
|---|---|---|
| [001](ADR-001-camadas-verificadas-por-archunit.md) | Arquitetura em camadas, verificada por ArchUnit | Aceita |
| [002](ADR-002-postgresql-com-schema-do-flyway.md) | PostgreSQL, com o schema definido pelo Flyway | Aceita |
| [003](ADR-003-vo-em-record-e-mapstruct.md) | Contrato em `record`, convertido pelo MapStruct | Aceita |
| [004](ADR-004-jwt-sem-estado-com-versao.md) | JWT sem sessão, com versão do token | Aceita |
| [005](ADR-005-autorizacao-por-papel-e-posse.md) | Autorização por papel e posse, decidida antes do service | Aceita |
| [006](ADR-006-erros-em-problemdetail.md) | Erros em ProblemDetail, diferenciados pelo `type` | Aceita |
| [007](ADR-007-rest-versionado-com-hateoas.md) | REST versionado na rota, com listas em HATEOAS | Aceita |
| [008](ADR-008-anuncio-como-agregado-unico.md) | Um anúncio, com detalhe de imóvel ou de veículo | Aceita |
| [009](ADR-009-fotos-em-storage-s3.md) | Fotos em storage compatível com S3, atrás de uma porta | Aceita |
| [010](ADR-010-eventos-internos-apos-o-commit.md) | Eventos internos, tratados após o commit em outra thread | Aceita |
| [011](ADR-011-notificacao-no-site-como-fonte.md) | A notificação no site é a fonte de verdade | Aceita |
| [012](ADR-012-busca-e-raio-em-jpql.md) | Busca e raio em JPQL, sem extensão no banco | Aceita |
| [013](ADR-013-pagamento-confirmado-pelo-administrador.md) | Pagamento confirmado pelo administrador | Aceita |
| [014](ADR-014-testes-e-evidencias.md) | Testes rápidos na suíte, evidência contra a infraestrutura real | Aceita |

As decisões de produto, como permitir só ao corretor anunciar, estão na
[seção 11 dos requisitos](../requisitos/requisitos-corretoria-v2_0.md). As do frontend estão no
[repositório de lá](https://github.com/felipe11dias/corretoria-social-front/tree/main/docs/adr).

## Como ler

Estas 14 decisões foram escritas em 30/12/2026, depois de implementadas. A **Data** é a da decisão, conforme os
relatórios, os requisitos e o histórico do Git.

**† marca a alternativa analisada só agora.** Não há registro de que ela tenha sido avaliada na época.

## Como registrar uma decisão

- O nome é `ADR-NNN-titulo-curto.md`, com o número seguinte.
- As seções são Contexto, Decisão, Alternativas descartadas, Consequências, Fontes e Histórico.
- **ADR aceita não é reescrita.** Mudou a decisão, crie outra e marque a antiga como `Substituída por ADR-NNN`.
- Quando mudar uma decisão, atualize o DAS na mesma mudança.
