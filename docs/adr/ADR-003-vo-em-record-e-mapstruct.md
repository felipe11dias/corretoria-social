# ADR-003: Contrato em `record`, convertido pelo MapStruct

| Campo | Valor |
|---|---|
| **Status** | Aceita |
| **Data** | 25/07/2026 |
| **Decisor** | Felipe Dias Mac Dowell |

## Contexto

Devolver a entidade JPA exporia senha e estrutura do banco, e amarraria o contrato ao schema. Separar os dois exige
conversão nos dois sentidos, e um campo esquecido nessa conversão costuma passar sem aviso.

## Decisão

- Todo objeto de fronteira é um **`record`**: `...Request` na entrada e `...Response` na saída, em `vo.v1`.
- Valores com regra própria (`Email`, `ZipCode`, `PhotoContent`) validam e normalizam no construtor, em `vo.shared`.
- A conversão é do **MapStruct**, com `unmappedTargetPolicy=ERROR`: campo novo sem mapeamento **não compila**.
- Dono, situação e senha ficam fora do mapper. Quem os define é o service.

## Alternativas descartadas

- **DozerMapper.** Descontinuado e incompatível com `record`.
- **Conversão manual.** Repetitiva, e o campo esquecido só aparece em uso.

## Consequências

**Ganhos**
- O schema muda sem quebrar o contrato, e o contrário também.
- O build aponta o campo que faltou.
- Sem reflexão em execução.

**Custos**
- Muitos arquivos pequenos: um campo novo passa por entidade, VO, mapper e migration.
- Lombok e MapStruct dependem de uma ordem fixa de processadores no `pom.xml`.

## Fontes

- [`pom.xml`](../../pom.xml) e pacotes [`vo`](../../src/main/java/com/corretoria/vo) e [`mapper`](../../src/main/java/com/corretoria/mapper)
- [relatório da Fase 1](../relatorios/relatorio-corretoria-v1_0.md), "Decisões Técnicas"

## Histórico

- **30/12/2026:** registrada como Aceita, a partir do código e dos relatórios.
