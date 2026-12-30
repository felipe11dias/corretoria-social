# ADR-001: Arquitetura em camadas, verificada por ArchUnit

| Campo | Valor |
|---|---|
| **Status** | Aceita |
| **Data** | 25/07/2026 |
| **Decisor** | Felipe Dias Mac Dowell |

## Contexto

O projeto começou por identidade e gestão de usuários, com regras diretas, e depois recebeu anúncios, propostas e a
parte social. Precisava de uma separação clara de responsabilidades que resistisse a esse crescimento.

Convenção escrita se perde. Uma dependência errada entra em uma linha de `import` e passa despercebida na revisão.

## Decisão

Usaremos **arquitetura em camadas** em um único módulo Maven, com pacotes por responsabilidade:

`controller → service → repository → entity/enums`

- `vo`, `mapper`, `exception`, `security`, `config`, `event` e `util` são transversais, cada um com a sua regra de acesso.
- `controller` só conhece VO. Entidade JPA não cruza a fronteira da API, nem na entrada nem na saída.
- `@Transactional` só existe em `service`, que por sua vez não conhece HTTP.
- `security` lê `repository` direto: resolver a identidade não é regra de negócio, e passar pelo `service` criaria ciclo.
- Ninguém depende de `config`.

As regras são **testes de ArchUnit**. Se uma falhar, o código muda, não a regra.

## Alternativas descartadas

- **Hexagonal ou Clean Architecture.** A mesma separação, com mais interfaces e conversões do que o escopo pedia.
- **Interface para todo `service`.** Só há interface quando ela isola infraestrutura, como `StorageService` e
  `MailService`.

## Consequências

**Ganhos**
- O build falha quando uma dependência viola a ordem, inclusive em código gerado.
- Há um lugar previsível para cada classe.

**Custos**
- O pacote agrupa por tipo, não por domínio. Os 22 arquivos `*Service` ficam lado a lado, e nada impede um
  service de um assunto de usar o repository de outro.
- O Surefire 3.5.3 ignora as regras sem falhar. A versão está fixada em 3.5.2, e a contagem precisa ser conferida: são 36.

**Ações**
- Reavaliar a divisão por domínio se os assuntos passarem a evoluir em equipes separadas. Isso pede nova ADR.

## Fontes

- [`ArchitectureTest`](../../src/test/java/com/corretoria/architecture/ArchitectureTest.java)
- [Skill de arquitetura](../../.claude/skills/corretoria-architecture-guard/SKILL.md), seções 2 e 4
- [relatório da Fase 1](../relatorios/relatorio-corretoria-v1_0.md), "Decisões Técnicas"

## Histórico

- **30/12/2026:** registrada como Aceita, a partir do código e dos relatórios.
