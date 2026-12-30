# DAS — Corretoria Backend

**DAS · Documento de Arquitetura de Software · `corretoria-social`**

Como a API da Corretoria se organiza, protege os dados, reage a eventos e é entregue.

| Campo | Valor |
|---|---|
| **Autor** | Felipe Dias Mac Dowell |
| **Versão** | 1.0 — primeira versão, 30/12/2026 |
| **Sistema** | `corretoria-social`, API 1.1.0 |
| **Escopo** | Só o backend: API, banco, storage de fotos e envio de e-mail. O produto inteiro está no [DAS do sistema](DAS-corretoria-sistema.md). |
| **Situação** | Funcional, com as Fases 1 e 2 concluídas. **Ainda não está pronto para produção** ([seção 7](#7-situação-e-pendências)). |

## Resumo para o arquiteto

| Tema | Decisão |
|---|---|
| Forma | Uma aplicação Spring Boot em camadas, com 36 regras de ArchUnit ([ADR-001](../adr/ADR-001-camadas-verificadas-por-archunit.md)) |
| Dados | PostgreSQL 16; o schema é do Flyway e o Hibernate só valida ([ADR-002](../adr/ADR-002-postgresql-com-schema-do-flyway.md)) |
| Contrato | `record` na fronteira, MapStruct na conversão ([ADR-003](../adr/ADR-003-vo-em-record-e-mapstruct.md)); REST em `/api/v1`, listas em HATEOAS ([ADR-007](../adr/ADR-007-rest-versionado-com-hateoas.md)) |
| Erros | RFC 7807, diferenciados pelo `type` ([ADR-006](../adr/ADR-006-erros-em-problemdetail.md)) |
| Sessão | JWT de uma hora, sem estado; trocar a senha derruba os tokens ([ADR-004](../adr/ADR-004-jwt-sem-estado-com-versao.md)) |
| Permissão | Papel e posse, conferidos antes do service ([ADR-005](../adr/ADR-005-autorizacao-por-papel-e-posse.md)) |
| Domínio | Um anúncio, com detalhe de imóvel ou de veículo ([ADR-008](../adr/ADR-008-anuncio-como-agregado-unico.md)) |
| Fotos | Storage compatível com S3, lido direto pelo navegador ([ADR-009](../adr/ADR-009-fotos-em-storage-s3.md)) |
| Assíncrono | Eventos internos após o commit, sem mensageria ([ADR-010](../adr/ADR-010-eventos-internos-apos-o-commit.md)) |
| Avisos | O registro no banco é a verdade; o e-mail complementa ([ADR-011](../adr/ADR-011-notificacao-no-site-como-fonte.md)) |
| Busca | JPQL, com distância por Haversine ([ADR-012](../adr/ADR-012-busca-e-raio-em-jpql.md)) |
| Pagamento | Pix conferido pelo administrador ([ADR-013](../adr/ADR-013-pagamento-confirmado-pelo-administrador.md)) |
| Verificação | Suíte rápida e evidências contra a infraestrutura real ([ADR-014](../adr/ADR-014-testes-e-evidencias.md)) |

## Sumário

1. [Visão geral](#1-visão-geral)
2. [Visão arquitetural](#2-visão-arquitetural)
3. [Contrato da API](#3-contrato-da-api)
4. [Atributos de qualidade](#4-atributos-de-qualidade)
5. [Dados](#5-dados)
6. [Infraestrutura e entrega](#6-infraestrutura-e-entrega)
7. [Situação e pendências](#7-situação-e-pendências)
8. [Riscos](#8-riscos)
9. [Governança e referências](#9-governança-e-referências)
10. [Histórico](#10-histórico)

---

## 1. Visão geral

O backend guarda os dados e aplica **todas** as regras de negócio e permissões da plataforma. Quem o consome não precisa
ser confiável: a API confere identidade, papel, posse e valores a cada chamada.

| Papel | O que a API permite |
|---|---|
| Visitante | Ler anúncios ativos, perfil, mural e avaliações de corretor, apoiadores e plano |
| Cliente (`ROLE_CUSTOMER`) | Propor, salvar busca, favoritar, acompanhar e avaliar quem já negociou com ele |
| Corretor (`ROLE_REALTOR`) | Publicar, enviar fotos, propor a partir de uma procura pública, escrever no mural, assinar o destaque |
| Administrador (`ROLE_ADMIN`) | Gerir usuários e anúncios, decidir denúncias, confirmar pagamentos, moderar o mural |

Papéis se acumulam. Qualquer pessoa com conta também denuncia, comenta, curte e doa.

**Fora do escopo:** conversa sem proposta, fechamento de transação ou comissão, cobrança automática, aluguel de veículo,
fila de aprovação de anúncios e busca por texto livre.

## 2. Visão arquitetural

### 2.1 Contexto (C4 nível 1)

![O frontend e o desenvolvedor usam o backend, que envia e-mails por um servidor externo](../c4/backend-contexto.png)

*Figura 1. Quem usa o backend e do que ele depende. Fonte editável:
[`backend-contexto.drawio`](../c4/backend-contexto.drawio).*

### 2.2 Contêineres (C4 nível 2)

![A API lê e grava no PostgreSQL, envia fotos ao storage e e-mails ao servidor SMTP; o frontend baixa as fotos direto do storage](../c4/backend-containers.png)

*Figura 2. Só a API acessa o banco. Fonte editável: [`backend-containers.drawio`](../c4/backend-containers.drawio).*

As imagens são exportadas do draw.io. Ao mudar um diagrama, exporte de novo.

### 2.3 Camadas da API

```mermaid
flowchart TB
  controller["controller<br/>rota, permissão, links"]
  service["service<br/>regra e transação"]
  repository["repository<br/>consultas JPQL"]
  entity["entity e enums<br/>estado do domínio"]
  security["security<br/>JWT e posse"]
  mapper["mapper"]
  vo["vo<br/>contrato"]
  event["event"]
  controller --> service --> repository --> entity
  controller --> vo
  service --> mapper --> vo
  mapper --> entity
  service --> event
  controller -.->|"@PreAuthorize"| security
  service --> security
  security --> repository
```

*Figura 3. Dependências principais. `exception`, `util` e `config` ficaram fora para facilitar a leitura.*

### 2.4 Domínios

Os pacotes são por camada. Por assunto, a API se divide assim:

| Domínio | Controllers | Endpoints | Tabelas principais |
|---|---|---:|---|
| Identidade | `Auth`, `User` | 10 | `users`, `roles`, `addresses`, `password_reset_tokens` |
| Anúncios | `Listing` | 8 | `listings`, `properties`, `vehicles`, `listing_photos` |
| Buscas e avisos | `SavedSearch`, `Notification` | 8 | `saved_searches`, `notifications` |
| Propostas | `Proposal` | 5 | `proposals`, `proposal_messages` |
| Social | `RealtorProfile`, `RealtorPost`, `Review`, `RealtorFollow`, `ListingFavorite` | 18 | `reviews`, `realtor_posts`, `realtor_follows`, `listing_favorites` |
| Moderação | `ListingReport` | 4 | `listing_reports` |
| Apoio e plano | `Donation`, `Supporter`, `RealtorSubscription` | 11 | `donations`, `realtor_subscriptions` |
| **Total** | **15** | **64** | |

### 2.5 Sequência: requisição autenticada

```mermaid
sequenceDiagram
  participant C as Cliente da API
  participant F as JwtAuthenticationFilter
  participant P as @PreAuthorize
  participant S as Service
  participant B as PostgreSQL
  C->>F: requisição com Bearer
  F->>F: confere assinatura e validade
  F->>B: carrega usuário, papéis e versão
  alt token inválido ou versão antiga
    F-->>C: 401 missing-token, se a rota exigir conta
  else válido
    F->>P: segue autenticada
    P->>B: quem é o dono?
    alt sem papel ou posse
      P-->>C: 403 access-denied
    else permitido
      P->>S: executa
      S->>B: regra e gravação na transação
      S-->>C: resposta em VO
    end
  end
```

*Figura 4. O filtro não recusa nada sozinho: sem token válido, a requisição segue como anônima.*

### 2.6 Sequência: publicar um anúncio

```mermaid
sequenceDiagram
  actor R as Corretor
  participant L as ListingService
  participant B as PostgreSQL
  participant M as ListingMatchingService
  participant N as NotificationService
  participant E as SMTP
  R->>L: POST /listings
  L->>B: grava o anúncio ativo
  L->>L: registra ListingPublishedEvent(id)
  L-->>R: 201
  Note over L,M: depois do commit, em outra thread
  M->>B: relê o anúncio e busca as procuras compatíveis
  loop cada procura
    M->>N: avisa o cliente
    N->>B: grava a notificação
    N->>E: envia o e-mail
    Note right of E: falha vira warn no log
  end
```

*Figura 5. O corretor não espera pelos avisos. As fotos são enviadas depois, uma por vez.*

### 2.7 Situações

| Recurso | Situações | Quem muda |
|---|---|---|
| Anúncio | `ACTIVE`, `PAUSED`, `REMOVED`, `COMPLETED` | Dono ou administrador |
| Proposta | `PENDING` → `ACCEPTED`, `REJECTED` ou `WITHDRAWN` | A contraparte decide; quem propôs retira |
| Denúncia | `OPEN` → `REVIEWED` ou `DISMISSED` | Administrador |
| Doação | `PENDING` → `CONFIRMED` ou `CANCELED` | Administrador; o doador só cancela |
| Assinatura | `PENDING` → `ACTIVE` ou `CANCELED`; `ACTIVE` → `CANCELED` | Administrador; o corretor só desiste do pendente |

Decisões de proposta e de denúncia são definitivas.

## 3. Contrato da API

| Tema | Regra |
|---|---|
| Fonte | Gerado do código em `/v3/api-docs`; Swagger em `/swagger-ui.html` |
| Base | `/api/v1`, JSON em `camelCase`, `Authorization: Bearer` |
| Listas | `_embedded`, `_links` e `page`. Lista vazia vem sem `_embedded` |
| Contadores | `X-Corretoria-Unread-Count` nos avisos e `X-Corretoria-Average-Score` nas avaliações |
| Erros | RFC 7807, com 15 valores de `type`, que não mudam |
| Repetição | `PUT` e `DELETE` de favorito, seguir, curtida e avaliação são idempotentes; os `POST` não são |
| Datas | `LocalDateTime`, **sem fuso** |
| Dinheiro | Número com duas casas, sempre em real |

O mapa de rotas e acessos está no [README](../../README.md#endpoints).

## 4. Atributos de qualidade

**Segurança**
- Rota nova nasce fechada. As leituras públicas são uma lista explícita no `SecurityConfig`.
- Senha em BCrypt. O token de redefinição é guardado só como *hash*, e o link leva o token depois do `#`, que o navegador
  não envia ao servidor.
- A resposta não revela se uma conta, um anúncio fora do ar ou uma proposta alheia existe.
- A API não configura CORS: espera ser chamada pela mesma origem do site.
- `/actuator/health` e `/actuator/info` são públicos. `/actuator/metrics` aceita **qualquer usuário autenticado**.
- **Não há limite de tentativas no login** nem limite por IP em endpoint algum.

**Desempenho**
- Listas paginadas e carga em lote (`@BatchSize`) para evitar uma consulta por item.
- Tempo de resposta e volume esperados: _A definir com stakeholders._ Não houve teste de carga.

**Disponibilidade**
- A aplicação não guarda sessão, então admite mais de uma instância. Isso **não foi testado**.
- Se o SMTP cair, a operação continua e o aviso fica no site. Se o banco cair, a API para.
- As esperas de SMTP são limitadas a 5 segundos cada. Não há nova tentativa automática em nenhuma integração.
- SLA, RTO e RPO: _A definir com stakeholders._

**Manutenção**
- 393 testes, 36 deles de arquitetura. Campo sem mapeamento não compila.

**Observabilidade**
- Log no console e Actuator (`health`, `info`, `metrics`).
- Central de logs, painéis e alertas: _A definir com stakeholders._

## 5. Dados

### 5.1 Modelo

```mermaid
erDiagram
  USERS ||--o{ ADDRESSES : tem
  USERS ||--o{ USER_ROLES : acumula
  ROLES ||--o{ USER_ROLES : "é dado a"
  USERS ||--o{ LISTINGS : publica
  LISTINGS ||--o| PROPERTIES : "é imóvel"
  LISTINGS ||--o| VEHICLES : "ou veículo"
  LISTINGS ||--o{ LISTING_PHOTOS : mostra
  USERS ||--o{ SAVED_SEARCHES : salva
  LISTINGS ||--o{ PROPOSALS : recebe
  USERS ||--o{ PROPOSALS : "é o cliente"
  SAVED_SEARCHES |o--o{ PROPOSALS : origina
  PROPOSALS ||--o{ PROPOSAL_MESSAGES : reúne
  USERS ||--o{ REVIEWS : "avalia ou é avaliado"
  USERS ||--o{ REALTOR_POSTS : escreve
  LISTINGS ||--o{ LISTING_REPORTS : "é denunciado"
  USERS ||--o{ NOTIFICATIONS : recebe
  USERS |o--o{ DONATIONS : doa
  USERS ||--o{ REALTOR_SUBSCRIPTIONS : assina
```

*Figura 6. As principais das 25 tabelas criadas pelas migrations `V1` a `V16`.*

### 5.2 Regras garantidas pelo banco

| Regra | Como |
|---|---|
| E-mail e login únicos | `uk_users_email`, `uk_users_login` |
| Veículo só à venda | `ck_listings_vehicle_only_sale` |
| Uma avaliação por par, e nunca de si mesmo | `uk_reviews_realtor_id_customer_id`, `ck_reviews_distinct_parties` |
| Um pedido de plano pendente por corretor | Índice único parcial `uk_realtor_subscriptions_pending_realtor_id` |
| Favorito, seguir e curtida sem repetição | `UNIQUE` em cada tabela |

"Uma denúncia aberta por pessoa e anúncio" é conferida **só no service**. Dois envios simultâneos podem criar duas.

### 5.3 Consistência e ciclo de vida

- Cada operação é uma transação no PostgreSQL. A comparação de buscas ocorre em seguida, em outra transação.
- **Banco e storage não têm transação comum.** Uma falha entre os dois pode deixar arquivo sem registro.
- Excluir a conta apaga anúncios, propostas, mural, buscas e avisos. As doações ficam, sem o doador. **Os arquivos das
  fotos continuam no storage.**
- `created_at` usa o fuso do servidor, e as regras de tempo usam UTC. Não se comparam os dois.
- Backup, retenção e expurgo: _A definir com stakeholders._

## 6. Infraestrutura e entrega

| Serviço do Compose | Imagem | Porta | Papel |
|---|---|---|---|
| `app` | `corretoria-api:1.1.0` | 8080 | API, sem usuário root |
| `db` | `postgres:16` | 5432 | Banco, com volume próprio |
| `storage` | `minio/minio` | 9000, 9001 | Fotos e console |
| `storage-init` | a mesma do MinIO | — | Cria o *bucket* e libera a leitura; roda uma vez |
| `mail` | `axllent/mailpit` | 1025, 8025 | Recebe os e-mails de desenvolvimento |

- **Subida:** a API espera banco e storage saudáveis e aplica as migrations. Se o schema não bater, ela não sobe.
- **Configuração:** tudo vem de variável de ambiente, com padrão para desenvolvimento. As que exigem revisão estão no
  [README](../../README.md#configuração).
- **Build:** a imagem é gerada em dois estágios e **não executa os testes**.
- **CI/CD:** não existe. A suíte só roda na máquina de quem desenvolve.
- **Produção** (hospedagem, HTTPS, storage e SMTP definitivos): _A definir com stakeholders._

## 7. Situação e pendências

**Pronto:** identidade, anúncios, buscas salvas e avisos, propostas, social, moderação, doações e destaque pago. As
[evidências](../evidencias/fase-2/000-resumo.md) mostram cada retorno exercitado contra a infraestrutura real.

| Pendência | Prioridade |
|---|---|
| Criar o CI com a suíte completa | Antes de produção |
| Remover as contas de demonstração (`V2`, `V3`) e o `JWT_SECRET` padrão | Antes de produção |
| Limitar tentativas de login e requisições por IP, no proxy ou na API | Antes de produção |
| Restringir `/actuator/metrics` ao administrador ou à rede interna | Antes de produção |
| Definir preço, duração do plano e chave Pix | Antes de produção |
| Definir backup, metas de desempenho e monitoramento | Antes de produção |
| Medir a busca por raio e a comparação de buscas com volume realista | Antes de produção |
| Tratar cabeçalhos de proxy, para que os links HATEOAS usem o endereço público | Antes de integrar o site |
| Enviar as datas com fuso | Antes de integrar o site |
| Marcar os campos obrigatórios das respostas no OpenAPI | Antes de integrar o site |
| Apagar do storage as fotos de contas excluídas | A planejar |
| Tirar o envio de e-mail da requisição | A planejar |
| Impedir que o administrador exclua a si mesmo ou o último administrador | A avaliar |

## 8. Riscos

| Risco | Efeito | Resposta |
|---|---|---|
| Sem CI | Código com teste vermelho chega à `main` | Automatizar a suíte |
| Testes simulados não alcançam o banco | Erro de consulta só aparece em execução | Exercitar o endpoint; rodar a coleta ao fechar a fase |
| Fila de eventos em memória | Avisos perdidos se a aplicação parar | Aceito hoje; gatilho na [ADR-010](../adr/ADR-010-eventos-internos-apos-o-commit.md) |
| E-mail enviado durante a requisição | Resposta lenta com SMTP lento | Esperas de 5 segundos; mover para depois do commit |
| Busca por raio sem índice espacial | Lentidão com muitos anúncios | Medir; gatilho na [ADR-012](../adr/ADR-012-busca-e-raio-em-jpql.md) |
| Conferência manual do Pix | Atraso ou erro na ativação | Referência em cada pedido; gatilho na [ADR-013](../adr/ADR-013-pagamento-confirmado-pelo-administrador.md) |
| Foto pública por URL | Imagem de anúncio pausado segue acessível | Nome aleatório; leitura controlada exige nova ADR |

## 9. Governança e referências

Uma decisão nova vira ADR. ADR aceita não é reescrita: é substituída. Este DAS muda em marcos, como o fim de uma fase.
A lista das 14 decisões está no [índice de ADRs](../adr/README.md).

| Para saber | Leia |
|---|---|
| O produto inteiro e a relação entre as partes | [DAS do sistema](DAS-corretoria-sistema.md) |
| Como executar, rotas e erros | [README](../../README.md) |
| Requisitos e o que mudou neles | [Fase 1](../requisitos/requisitos-corretoria-v1_0.md) e [Fase 2](../requisitos/requisitos-corretoria-v2_0.md) |
| Defeitos, verificações e limitações | [Fase 1](../relatorios/relatorio-corretoria-v1_0.md) e [Fase 2](../relatorios/relatorio-corretoria-v2_0.md) |
| Regras de domínio e armadilhas | [`CLAUDE.md`](../../CLAUDE.md) |

## 10. Histórico

| Data | Versão | Alteração | Autor |
|---|---|---|---|
| 30/12/2026 | 1.0 | Primeira versão, sobre a API 1.1.0 | Felipe Dias Mac Dowell |
