# Corretoria

API REST de uma plataforma que reúne todos os corretores em um só lugar. Corretores publicam
anúncios de imóveis e automóveis; clientes buscam, salvam procuras, negociam por propostas e
avaliam; o administrador gere usuários e modera. É só backend: não há frontend neste repositório.

Java 21 · Spring Boot 3.5.16 · PostgreSQL 16 · Flyway · MinIO/S3 · JWT · MapStruct · ArchUnit.
Pacote raiz `com.corretoria`, versão 1.1.0.

## Estado atual (dezembro de 2026)

- **Fase 1, identidade:** concluída, com relatório e 41 evidências em `docs/evidencias/`.
- **Fase 2, domínio:** concluída, com relatório e 251 evidências em `docs/evidencias/fase-2/`. Clusters
  A (anúncios), B (busca salva e notificações), C (propostas), D (social) e E (moderação).
- **Apoio e assinaturas:** doações com ranking público, destaque pago do corretor e recuperação de
  senha estão implementados, fora dos cinco clusters.
- **Suíte:** 393 testes, dos quais 36 regras de ArchUnit. Atualize estes números quando mudarem.

O domínio está funcional, mas o projeto ainda não está pronto para produção:

- Não há CI: o build só é verificado localmente.
- Não há teste automatizado contra banco, storage ou SMTP reais. `docs/evidencias/fase-2/coletar.py`
  exercita todos eles, mas é executado à mão e exige banco vazio.
- Não há gateway de pagamento: o administrador confere o Pix e confirma à mão. Preço e duração do
  plano no `application.yml` são valores de exemplo.
- O limite da recuperação de senha é por conta. Não há limite por IP em nenhum endpoint: isso fica
  para o proxy ou gateway.
- As migrations `V2` e `V3` criam usuários de demonstração com senha conhecida, e
  `JWT_SECRET` tem valor padrão de exemplo.

## Comandos

Use o Maven Wrapper; não há `java` nem `mvn` no `PATH` da máquina do autor (Windows).

```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\ms-21.0.11"
.\mvnw.cmd -B test                               # suíte completa, cerca de 2 min
.\mvnw.cmd -B test "-Dtest=ListingServiceTest"   # uma classe
.\mvnw.cmd -B test "-Dtest=ArchitectureTest"     # só as regras de arquitetura
docker compose up -d db storage storage-init mail
.\mvnw.cmd spring-boot:run                       # aplicação fora do Docker
docker compose up --build                        # tudo em contêiner
```

- **Confira a contagem, não só o `BUILD SUCCESS`.** `ArchitectureTest` deve reportar 36 testes. O
  Surefire está fixado em 3.5.2 porque a 3.5.3 ignora os testes do ArchUnit e deixa o build verde
  com `Tests run: 0`. Refaça a conferência ao atualizar Spring Boot, Surefire ou ArchUnit.
- As portas 5432 e 8080 costumam estar ocupadas nessa máquina. Defina `DB_PORT=5433` antes do
  compose e da aplicação, e rode-a com `"-Dspring-boot.run.arguments=--server.port=8081"`.
- Swagger em `/swagger-ui.html`; e-mails de desenvolvimento em `http://localhost:8025`.
- `docker compose down -v` apaga os dados do banco e do storage. Só execute se for pedido.

## Antes de escrever Java

Aplique as três skills de `.claude/skills/`, nesta ordem:

1. `corretoria-naming-standards`: nomes e glossário do domínio.
2. `corretoria-architecture-guard`: em qual camada a classe mora; tem poder de veto.
3. `corretoria-java-clean-solid`: estilo, SOLID e testes.

As cópias do repositório prevalecem sobre as instaladas como plugin. Um conceito novo entra no
glossário **antes** do primeiro código.

O motivo das decisões está nas ADRs (`docs/adr/`); as skills dizem como aplicá-las. Se uma skill contrariar uma
ADR vigente, vale a ADR, e a skill é corrigida na mesma mudança.

## Arquitetura

`controller → service → repository → entity/enums`, sem pular nem inverter camada. Pacotes
transversais: `vo`, `mapper`, `exception`, `security`, `config`, `event`, `util`.

O `ArchitectureTest` impõe as regras. Se uma falhar, corrija o código; não relaxe a regra nem
exclua pacotes dela. As que mais surpreendem:

- **Controller não importa `enums` nem `entity`.** Filtro por enum entra em um VO que resolve o
  padrão, como `ListingReportSearchRequest.effectiveStatus()`.
- **Ninguém depende de `config`.** Classes `*Properties` moram onde são usadas (`security`,
  `service`).
- **`@Transactional` só em `service`**, e service não conhece `org.springframework.web`.
- **`security` lê `repository` direto** e não depende de `service`, para não criar ciclo.
- **Evento é um `record` que carrega só o id.** Quem consome relê o estado do banco.
- Todo VO é `record`; "DTO" não aparece em nome de classe.

Padrões a seguir ao criar código:

- **Agregados:** só a raiz tem repository. `Property`, `Vehicle` e `ListingPhoto` vivem sob
  `Listing` por cascade, como `Address` sob `User`. Não há herança JPA entre tipos de anúncio.
- **Auditoria:** entidades com ciclo de vida estendem `Auditable`. Vínculos puros (favorito,
  seguir, curtida) têm só `createdAt`, `UNIQUE` no banco e `PUT`/`DELETE` idempotentes.
- **Mapper:** `unmappedTargetPolicy=ERROR`, então campo novo exige mapeamento ou `ignore`. Dono,
  situação e senha ficam fora do mapper de propósito.
- **Infraestrutura:** o service depende da porta (`StorageService`, `MailService`); a implementação
  leva o nome da tecnologia (`S3StorageService`, `SmtpMailService`).
- **Tempo:** injete `Clock` quando o instante fizer parte da regra.

## Regras de domínio que não podem quebrar

**Identidade e acesso**
- Identidade e posse vêm do token, nunca do corpo. A posse é barrada no controller com
  `@PreAuthorize` e um bean por agregado (`@listingSecurity.isOwner(#id, authentication)`).
- Autocadastro nunca concede `ROLE_ADMIN`. O papel do corretor é `ROLE_REALTOR`.
- Um usuário pode acumular papéis: não presuma que corretor e cliente são pessoas diferentes.
- `Response` nunca expõe senha, hash ou token, exceto `AuthResponse`.
- Senha de usuário existente só muda por `User.changePassword`, que avança `tokenVersion` e derruba
  os JWT já emitidos. `setPassword` é só do cadastro.
- Pedir recuperação de senha responde sempre `202`, inclusive acima do limite por conta: outra
  resposta revelaria quem tem cadastro.
- Leitura pública só em `PUBLIC_GET_ENDPOINTS` do `SecurityConfig`: catálogo, mural,
  avaliações, perfil do corretor, apoiadores e plano.
  A vitrine de procura exige token, porque revela o que a pessoa quer, onde e por quanto.

**Anúncios**
- Só corretor oferta. O anúncio é de imóvel **ou** de veículo, o tipo é imutável, e veículo só
  admite `SALE`.
- A publicação é imediata. A busca sem `status` devolve só `ACTIVE`; ver outra situação exige ser
  o dono ou administrador. Na consulta por id, os demais recebem `404`, como se não existisse.
- O banco guarda a chave da foto (`storageKey`); a URL é montada na resposta.

**Busca salva e notificações**
- Só cliente cria busca salva. O casamento ocorre ao publicar, de forma assíncrona e após o commit.
- A notificação in-app é a fonte de verdade; falha de e-mail vira `warn` e não desfaz a operação.
- Nem o administrador lê notificação alheia.

**Propostas**
- A direção é deduzida de quem está autenticado. O corretor precisa partir de uma busca pública.
- O valor fica abaixo do dobro do preço pedido, nas duas direções.
- A contraparte aceita ou recusa; quem propôs retira. Todo desfecho é definitivo.
- Contraproposta é mensagem no thread, não um estado. Só os dois participantes têm acesso.

**Social e moderação**
- Avaliar exige proposta prévia entre as partes, mesmo não aceita. Há uma avaliação por par, e a
  nova substitui a anterior.
- Qualquer autenticado denuncia; só o administrador vê a fila e decide.
- Decidir uma denúncia não altera o anúncio, e o corretor denunciado não é avisado.
  Quem denunciou é avisado do desfecho, sem saber quem decidiu.

**Apoio e assinaturas**
- A API não movimenta dinheiro. Doação e assinatura nascem `PENDING`; só o administrador confirma.
- O ranking só tem doação confirmada de quem aceitou aparecer.
- O destaque pago é visual e identificado: não muda a ordem da busca nem permissão alguma.
- Renovação começa quando o período atual termina. `users.highlighted_until` é a leitura rápida.

**Fora do escopo atual:** chat livre, fechamento de transação ou comissão, cobrança
automática, aluguel de veículo e fila de aprovação de anúncios.

## API e erros

- Rotas em `/api/v1`, substantivo no plural e em `kebab-case`; JSON em `camelCase`; respostas
  paginadas com HATEOAS. Devolva `PagedModel`, nunca `Page`:
  o `ArchitectureTest` recusa.
- Erros seguem ProblemDetail (RFC 7807). Lance exceção de domínio no service; o
  `GlobalExceptionHandler` traduz para HTTP.
- O `type` de `ProblemType` é contrato publicado: não altere um existente. Crie um novo só quando
  o cliente precisar reagir de forma diferente.
- Mensagens ao usuário em português; identificadores em inglês.

## Banco de dados

- O schema muda só por migration, com `ddl-auto: validate`. A última é a `V16`; a próxima é a `V17`.
- Nunca edite uma migration já aplicada.
- Invariantes importantes também viram `CHECK` ou `UNIQUE`, com nome explícito
  (`pk_`, `fk_`, `uk_`, `ck_`, `idx_`).
- Prefira JPQL; hoje não há consulta nativa no projeto.

**`created_at` está no fuso do servidor e o `Clock` está em UTC.** Não compare os dois em uma regra:
parta de um instante gravado com o `Clock`, como `expires_at` (ver `PasswordRecoveryService`).

Três defeitos que os testes com mock não pegaram:

- **`lower(:param)` com parâmetro nulo falha no PostgreSQL.** Normalize o critério em Java e
  aplique `lower` só na coluna (ver `ListingRepository.search`).
- **`:data IS NULL` com data nula também falha**, porque o PostgreSQL não infere o tipo. Use
  `cast(:data as LocalDateTime) IS NULL` (ver `highlightedAt` em `ListingRepository.search`).
- **`save()` em entidade que já tem id é `merge`** e grava uma cópia do filho novo, que volta com
  `id: null`. Para devolver o id do filho, use `flush()` (ver `ListingService.addPhoto`).

## Testes

- Regra nova nasce com teste, incluindo o caminho de recusa. Service usa Mockito puro; controller
  usa `@WebMvcTest` com o `SecurityConfig` real para provar a autorização.
- `@Nested` por operação, `@DisplayName` em português, AssertJ e BDDMockito (`given`/`then`).
- Mudou query, mapeamento JPA, cascade ou migration? A suíte não alcança isso. Suba a
  infraestrutura e exercite o endpoint: caminho feliz, um caso de posse e um de filtro. Se não
  puder, diga que não foi verificado.

## Ao concluir uma mudança

1. Suíte completa verde, com a contagem conferida.
2. Endpoint novo ou alterado: anotações OpenAPI, coleção em `postman/` e tabelas do `README.md`.
3. Pacote ou categoria nova de classe: regra em `ArchitectureTest`, skill de arquitetura e a cópia
   em `reference/ArchitectureTest.java`.
4. Variável de ambiente nova: `application.yml`, `docker-compose.yml` e `.env.example`; no `README.md`,
   só se exigir revisão antes de produção.
5. Versão nova: `pom.xml` e a tag da imagem no `docker-compose.yml`.
6. Decisão de arquitetura nova ou alterada: nova ADR em `docs/adr/`, a tabela da seção 4 da skill de
   arquitetura, as regras das skills afetadas e o DAS do backend. Se mudar a relação
   com o site, também o DAS do sistema. ADR aceita não é reescrita. Diagrama em `docs/c4/` alterado: exporte o
   PNG de novo.

Git: branch `<tipo>/<escopo>-<descrição>` (`feat/listing-core`) e Conventional Commits em
português com escopo (`feat(proposal): ...`). O corpo explica o porquê da decisão. Só faça commit
ou push quando for pedido.

## Documentação

| Para saber | Leia |
|---|---|
| Execução, mapa de endpoints, permissões e tipos de erro | `README.md` |
| Parâmetros, corpos e retornos de cada endpoint | Swagger (anotações nos controllers) |
| Variáveis de ambiente | `.env.example`; as que exigem revisão em produção, `README.md` |
| O produto inteiro e a relação entre as partes | `docs/DAS/DAS-corretoria-sistema.md` |
| Arquitetura, pendências e riscos do backend | `docs/DAS/DAS-corretoria-backend.md` |
| Motivo de cada decisão de arquitetura | `docs/adr/README.md` |
| Requisitos e decisões da Fase 2 | `docs/requisitos/requisitos-corretoria-v2_0.md` (Conformidade e seções 6, 11 e 12) |
| Decisões, defeitos e limitações da Fase 2 | `docs/relatorios/relatorio-corretoria-v2_0.md` |
| Decisões e defeitos da Fase 1 | `docs/relatorios/relatorio-corretoria-v1_0.md` |
| Requisitos da Fase 1, em resumo | `docs/requisitos/requisitos-corretoria-v1_0.md` |

Em caso de conflito, vale o código com seus testes, depois o `README.md`, depois os requisitos.
O DAS e as ADRs são mantidos; requisitos, relatórios e evidências são registros de época. Divergência
já conhecida:

- Nos dois documentos de requisitos, o corpo preserva o texto original. O que a implementação mudou
  está em "Conformidade com a implementação" (v2.0) e na seção 9 (v1.0), que prevalecem.
