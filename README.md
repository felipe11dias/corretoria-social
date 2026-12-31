# Corretoria

API REST de uma plataforma que reúne corretores em um só lugar. Corretores publicam anúncios de
imóveis e automóveis; clientes buscam, salvam procuras, negociam por propostas e avaliam; o
administrador gere usuários e modera. Este repositório contém só o backend.

**Stack:** Java 21, Spring Boot 3.5, PostgreSQL 16, Flyway, MinIO/S3, JWT, MapStruct e ArchUnit.

## Situação

- **Pronto:** identidade, anúncios, busca salva e notificações, propostas, camada social,
  moderação, doações e destaque pago do corretor.
- **Antes de produção:** não há CI, teste automatizado contra banco, storage ou SMTP reais, nem
  limite de requisições por IP. O pagamento via Pix é conferido à mão pelo administrador.

## Como executar

Você precisa de Docker com Docker Compose. O JDK 21 só é necessário para rodar a aplicação ou os
testes fora do Docker; o Maven vem no wrapper.

```bash
docker compose up --build
```

| Serviço | Endereço |
|---------|----------|
| API | `http://localhost:8080` |
| Swagger | `http://localhost:8080/swagger-ui.html` |
| Health check | `http://localhost:8080/actuator/health` |
| E-mails de desenvolvimento | `http://localhost:8025` |
| Console do storage | `http://localhost:9001` (`minioadmin` / `minioadmin`) |

Para rodar só a aplicação fora do Docker, com `JAVA_HOME` apontando para o JDK 21:

```bash
docker compose up -d db storage storage-init mail
./mvnw spring-boot:run
```

No Windows, use `.\mvnw.cmd`. O comando `docker compose down` encerra tudo; com `-v`, apaga também
os dados do banco e do storage.

### Configuração

Todas as variáveis têm valor padrão. Para mudar alguma no Docker Compose, copie
[`.env.example`](.env.example), que descreve cada uma, para `.env`. Fora do Docker, defina-as no
ambiente: a aplicação não lê o `.env`.

Revise estas antes de publicar a API:

| Variável | Por quê |
|----------|---------|
| `JWT_SECRET` | O padrão é público. Exige ao menos 32 caracteres |
| `DB_PASSWORD`, `STORAGE_ACCESS_KEY`, `STORAGE_SECRET_KEY` | Os padrões são de desenvolvimento |
| `STORAGE_PUBLIC_BASE_URL` | Endereço das fotos visto pelo navegador |
| `PASSWORD_RESET_URL` | Página do frontend que recebe o link de redefinição |
| `PAYMENT_PIX_KEY`, `PAYMENT_RECEIVER_NAME` | Vazias, o pedido sai sem instrução de pagamento |
| `SUBSCRIPTION_PRICE`, `SUBSCRIPTION_PERIOD` | Preço e duração do destaque são valores de exemplo |

Sem `MAIL_HOST`, os e-mails vão para o servidor de desenvolvimento e não chegam a ninguém. Para
usar um SMTP real, defina as variáveis `MAIL_*`.

### Usuários de demonstração

| Login | Senha | Papel |
|-------|-------|-------|
| `corretor.demo` | `corretor12345` | `ROLE_REALTOR` |
| `cliente.demo` | `cliente12345` | `ROLE_CUSTOMER` |
| `admin.demo` | `admin12345` | `ROLE_ADMIN` |

As migrations `V2` e `V3` criam essas contas em qualquer ambiente. **Remova-as antes de publicar a
API.**

## Usando a API

Obtenha o token e envie-o no cabeçalho `Authorization` das rotas protegidas:

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"login":"admin.demo","password":"admin12345"}'

curl http://localhost:8080/api/v1/users -H "Authorization: Bearer <token>"
```

O campo `login` também aceita o e-mail. No Swagger, cole o token em **Authorize**.

### Papéis

- **Visitante:** lê o que é público, sem token.
- **Cliente** (`ROLE_CUSTOMER`): salva buscas, propõe, favorita, acompanha e avalia corretores.
- **Corretor** (`ROLE_REALTOR`): publica anúncios e propõe a partir de uma procura pública.
- **Administrador** (`ROLE_ADMIN`): gere usuários, decide denúncias e confirma pagamentos. Não é
  obtido por autocadastro.

Um usuário pode acumular papéis.

### Endpoints

Todas as rotas começam com `/api/v1`. Parâmetros, corpos e retornos estão no Swagger.

Toda lista paginada tem o mesmo formato: itens em `_embedded`, navegação em `_links` e contagem em
`page`. Quando não há itens, `_embedded` não vem na resposta.

| Recurso | Rotas | Acesso |
|---------|-------|--------|
| Autenticação | `POST /auth/login`, `/auth/password-recovery`, `/auth/password-reset` | Público |
| Usuários | `POST /users` | Público |
| | `GET /users/me` | Autenticado |
| | `GET`, `PUT`, `DELETE /users/{id}` · `PATCH /users/{id}/password` | O próprio ou administrador |
| | `GET /users` | Administrador |
| Anúncios | `GET /listings`, `/listings/{id}` | Público se ativo; senão, dono ou administrador |
| | `POST /listings` | Corretor |
| | `PUT /listings/{id}` · `PATCH /listings/{id}/status` | Dono ou administrador |
| | `POST /listings/{id}/photos` · `DELETE /listings/{id}/photos/{photoId}` · `PATCH /listings/{id}/photos/{photoId}/cover` | Dono ou administrador |
| Buscas salvas | `GET`, `POST /saved-searches` | Cliente |
| | `GET /saved-searches/public` | Autenticado |
| | `PUT`, `DELETE /saved-searches/{id}` | Dono ou administrador |
| Notificações | `GET /notifications` · `PATCH /notifications/read`, `/notifications/{id}/read` | Só o destinatário |
| Propostas | `GET`, `POST /proposals` | Autenticado; a lista traz só as próprias |
| | `GET /proposals/{id}` · `PATCH /proposals/{id}/status` · `POST /proposals/{id}/messages` | Só os dois participantes |
| Corretores | `GET /realtors/{id}`, `/realtors/{id}/reviews`, `/realtors/{id}/posts` | Público |
| | `PUT /realtors/{id}/reviews` | Cliente que já negociou com o corretor |
| | `GET /realtors/{id}/reviews/mine` | Autenticado |
| Favoritos e seguidos | `PUT`, `DELETE /listings/{id}/favorite`, `/realtors/{id}/follow` · `GET /favorites`, `/follows` | Cliente |
| Mural | `POST /realtors/{id}/posts` · `PUT /posts/{id}` | Dono do mural |
| | `DELETE /posts/{id}` | Dono do mural ou administrador |
| | `POST /posts/{id}/comments` · `PUT`, `DELETE /posts/{id}/like` | Autenticado |
| | `DELETE /posts/{id}/comments/{commentId}` | Autor, dono do mural ou administrador |
| Denúncias | `POST /listings/{id}/reports` · `GET /reports/mine` | Autenticado |
| | `GET /reports` · `PATCH /reports/{id}/status` | Administrador |
| Doações | `POST /donations` · `GET /donations/mine` | Autenticado |
| | `GET /donations` | Administrador |
| | `PATCH /donations/{id}/status` | Administrador; o doador só cancela |
| | `GET /supporters`, `/supporters/summary` | Público |
| Assinaturas | `GET /subscriptions/plan` | Público |
| | `POST /subscriptions` · `GET /subscriptions/mine` | Corretor |
| | `GET /subscriptions` | Administrador |
| | `PATCH /subscriptions/{id}/status` | Administrador; o corretor só cancela o pedido pendente |

### Erros

Os erros seguem ProblemDetail (RFC 7807). Trate-os pelo campo `type`, porque erros diferentes
compartilham o mesmo status:

| Status | `type`, com prefixo `https://api.corretoria.app/problems/` |
|-------:|------------------------------------------------------------|
| 400 | `validation-error`, `invalid-field-format`, `invalid-listing`, `invalid-saved-search`, `invalid-proposal`, `invalid-password`, `invalid-password-reset-token` |
| 401 | `authentication-failed`, `missing-token` |
| 403 | `forbidden-operation`, `access-denied`, `review-not-allowed` |
| 404 | `resource-not-found` |
| 409 | `duplicate-resource` |
| 500 | `internal-error` |

### Postman

Importe a [coleção](postman/Corretoria.postman_collection.json) e execute-a de cima para baixo: os
scripts preenchem tokens e ids. O envio de foto exige escolher um arquivo e fica fora da execução
automática.

## Testes

```bash
./mvnw test
```

São 396 testes, 36 deles regras de arquitetura (ArchUnit). Confira a contagem, não só o
`BUILD SUCCESS`: o Surefire 3.5.3 ignora as regras do ArchUnit sem falhar, e por isso o `pom.xml`
fixa a versão 3.5.2.

## Arquitetura

As camadas são `controller → service → repository → entity`, e o `ArchitectureTest` falha o build
quando uma dependência viola essa ordem. O schema muda só por migration do Flyway, em
`src/main/resources/db/migration`.

A visão completa está no [DAS do backend](docs/DAS/DAS-corretoria-backend.md), e o motivo de cada escolha,
nas [ADRs](docs/adr/README.md).

## Documentação

| Documento | Conteúdo |
|-----------|----------|
| [DAS do sistema](docs/DAS/DAS-corretoria-sistema.md) | O produto inteiro: site, API, banco, storage e suas relações |
| [DAS do backend](docs/DAS/DAS-corretoria-backend.md) | Arquitetura desta API, pendências e riscos |
| [Decisões de arquitetura](docs/adr/README.md) | 14 ADRs, com motivo, alternativas e custos |
| [`CLAUDE.md`](CLAUDE.md) | Guia de desenvolvimento: regras de domínio, convenções e armadilhas |
| [Requisitos da Fase 2](docs/requisitos/requisitos-corretoria-v2_0.md) | Domínio de anúncios e o que mudou na implementação |
| [Requisitos da Fase 1](docs/requisitos/requisitos-corretoria-v1_0.md) | Plataforma de identidade |
| [Relatório da Fase 2](docs/relatorios/relatorio-corretoria-v2_0.md) | Entregas, decisões, verificação e limitações atuais |
| [Relatório da Fase 1](docs/relatorios/relatorio-corretoria-v1_0.md) | Decisões, defeitos e verificações de cada etapa |
| Evidências da [Fase 1](docs/evidencias/000-resumo.md) e da [Fase 2](docs/evidencias/fase-2/000-resumo.md) | 41 e 251 cenários executados contra a API |
| [`.claude/skills/`](.claude/skills) | Padrões de nomenclatura, arquitetura e código |

---

**Autor:** Felipe Dias Mac Dowell
