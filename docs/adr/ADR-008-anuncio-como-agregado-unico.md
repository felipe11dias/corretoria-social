# ADR-008: Um anúncio, com detalhe de imóvel ou de veículo

| Campo | Valor |
|---|---|
| **Status** | Aceita |
| **Data** | 31/07/2026 |
| **Decisor** | Felipe Dias Mac Dowell |

## Contexto

A plataforma anuncia imóveis e automóveis. Os dois têm dono, preço, local, situação, fotos, propostas e denúncias. Só os
atributos do bem diferem: quartos e área de um lado, marca e quilometragem do outro.

## Decisão

**`Listing` é a raiz única**, ligada a `Property` **ou** a `Vehicle`.

- Só a raiz tem repository. Detalhe e fotos são gravados por cascata, como `Address` em `User`.
- O tipo é imutável, e veículo só admite venda. O banco também impõe isso (`ck_listings_vehicle_only_sale`).
- Propostas, favoritos e denúncias apontam para `Listing` e não sabem de qual tipo ele é.
- A busca salva repete o desenho: `SavedSearch` com critérios de imóvel ou de veículo.

## Alternativas descartadas

- **Dois domínios paralelos.** Duplicaria propostas, fotos, favoritos e denúncias.
- **Atributos dinâmicos (EAV).** Perde tipo, validação e índice.
- **Herança JPA.** Amarra o modelo a uma estratégia de tabela e complica a consulta única do catálogo.
- **Duas chaves opcionais em `Listing`.** Permitiria anúncio com os dois detalhes ou com nenhum.

## Consequências

**Ganhos**
- Uma busca, um fluxo de proposta e uma moderação para os dois tipos.
- Um tipo novo de bem acrescenta uma tabela de detalhe.

**Custos**
- Que o detalhe existe e corresponde ao tipo é garantido pelo service, não pelo banco.
- A consulta do catálogo junta as duas tabelas de detalhe e tem muitos critérios opcionais.

## Fontes

- [`Listing`](../../src/main/java/com/corretoria/entity/Listing.java) e
  [`V6`](../../src/main/resources/db/migration/V6__create_listing_schema.sql)
- [requisitos da Fase 2](../requisitos/requisitos-corretoria-v2_0.md), seção 11, decisões 1, 13 e 19

## Histórico

- **30/12/2026:** registrada como Aceita, a partir do código e dos relatórios.
