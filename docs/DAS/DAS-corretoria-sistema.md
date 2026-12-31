# DAS — Corretoria, sistema completo

**DAS · Documento de Arquitetura de Software · Visão geral do produto**

Como site, API, banco, storage e serviços externos se relacionam para formar a Corretoria.

| Campo | Valor |
|---|---|
| **Autor** | Felipe Dias Mac Dowell |
| **Versão** | 1.0 — primeira versão, 30/12/2026 |
| **Sistema** | Corretoria: plataforma social de corretores, clientes e administração |
| **Escopo** | As partes do produto e **as relações entre elas**. O interior de cada parte está no DAS da frente. |
| **Situação** | O backend está funcional. O frontend está projetado, com protótipos aprovados e sem código. **As duas partes ainda não rodaram juntas.** |

**Os três documentos**

| Documento | Responde |
|---|---|
| **Este** | Quais são as partes, quem depende de quem e o que precisa combinar entre elas |
| [DAS do backend](DAS-corretoria-backend.md) | Como a API é organizada por dentro, e por quê ([14 ADRs](../adr/README.md)) |
| [DAS do frontend](https://github.com/felipe11dias/corretoria-social-front/blob/main/docs/DAS/DAS-corretoria-frontend.md) | Como o site é organizado por dentro, e por quê ([15 ADRs](https://github.com/felipe11dias/corretoria-social-front/tree/main/docs/adr)) |

> Em 30/12/2026, o DAS e as ADRs do frontend ainda não estavam na `main` daquele repositório. Os links funcionam depois
> que essa documentação for enviada.

**Legenda da situação**

- 🟢 **existe** — já está em um repositório e funciona.
- 🔵 **planejado** — ainda vai ser feito.

## Resumo para o arquiteto

| Tema | Decisão | Onde |
|---|---|---|
| Divisão | Dois repositórios, ligados só pelo contrato HTTP | [Seção 2](#2-as-partes) |
| Autoridade | Regra, permissão e dado são do backend; o site mostra e conduz | [Seção 2.3](#23-quem-é-dono-de-quê) |
| Contrato | OpenAPI gerado pela API; o site gera os tipos a partir dele | [Seção 3](#3-como-as-partes-conversam) |
| Origem | Um só endereço: o nginx entrega o site e encaminha `/api` | [Seção 3](#3-como-as-partes-conversam) |
| Sessão | JWT de uma hora, emitido pela API e guardado na aba do navegador | [Seção 5](#5-segurança-de-ponta-a-ponta) |
| Fotos | Entram pela API e saem direto do storage | [Seção 4.1](#41-publicar-um-anúncio-com-fotos) |
| Dinheiro | Pix por fora, conferido pelo administrador | [Seção 4.4](#44-apoiar-ou-assinar-o-destaque) |

## Sumário

1. [O produto](#1-o-produto)
2. [As partes](#2-as-partes)
3. [Como as partes conversam](#3-como-as-partes-conversam)
4. [Fluxos que atravessam o sistema](#4-fluxos-que-atravessam-o-sistema)
5. [Segurança de ponta a ponta](#5-segurança-de-ponta-a-ponta)
6. [Dados](#6-dados)
7. [Ambientes e entrega](#7-ambientes-e-entrega)
8. [Atributos de qualidade](#8-atributos-de-qualidade)
9. [Situação e caminho até a produção](#9-situação-e-caminho-até-a-produção)
10. [Riscos de integração](#10-riscos-de-integração)
11. [Governança](#11-governança)
12. [Histórico](#12-histórico)

---

## 1. O produto

Corretores anunciam imóveis e automóveis. Clientes buscam, propõem e avaliam. O diferencial é a camada social: o cliente
publica **o que procura** e o corretor propõe; o corretor tem um mural; e só quem negociou pode avaliar.

![Visitante, cliente, corretor e administrador usam a Corretoria, que depende do Google Maps e de um servidor de e-mail; o Pix acontece fora do sistema](../c4/sistema-contexto.png)

*Figura 1. Contexto (C4 nível 1). Fonte editável: [`sistema-contexto.drawio`](../c4/sistema-contexto.drawio).*

| Papel | O que busca na plataforma |
|---|---|
| Visitante | Ver anúncios e conhecer corretores antes de criar conta |
| Cliente | Achar um bem, negociar e avaliar o corretor |
| Corretor | Divulgar, encontrar quem procura e construir reputação |
| Administrador | Manter a plataforma: usuários, denúncias e pagamentos |

**Fora do produto:** aplicativo nativo, conversa sem proposta, fechamento do negócio, comissão, cobrança automática e busca
por texto livre.

## 2. As partes

### 2.1 Contêineres

![O nginx entrega a aplicação Angular e encaminha as chamadas para a API, que usa PostgreSQL, storage e SMTP; o navegador baixa fotos e mapa direto da origem](../c4/sistema-containers.png)

*Figura 2. Contêineres (C4 nível 2). Fonte editável: [`sistema-containers.drawio`](../c4/sistema-containers.drawio).*

| Parte | Responsabilidade | Tecnologia | Repositório | Situação |
|---|---|---|---|---|
| Servidor web | Entregar o site e encaminhar `/api` | nginx | `corretoria-social-front` | 🔵 |
| Aplicação web | Telas, estado e sessão no navegador | Angular 22 | `corretoria-social-front` | 🔵 |
| API | Regras, permissões e contrato | Java 21, Spring Boot 3.5 | `corretoria-social` | 🟢 |
| Banco | Guardar os dados | PostgreSQL 16 | `corretoria-social` | 🟢 |
| Storage | Guardar e servir as fotos | MinIO, compatível com S3 | `corretoria-social` | 🟢 |
| E-mail | Entregar avisos e links de senha | SMTP; Mailpit em desenvolvimento | Externo | 🟢 em desenvolvimento |
| Mapa | Mostrar e escolher o ponto | Google Maps | Externo | 🔵 |

### 2.2 Quem depende de quem

```mermaid
flowchart LR
  site["Site"] -->|obrigatória| api["API"]
  site -.->|opcional| maps["Google Maps"]
  site -.->|opcional| st["Storage"]
  api -->|obrigatória| db["PostgreSQL"]
  api -->|"só ao enviar ou apagar foto"| st
  api -.->|opcional| mail["SMTP"]
```

*Figura 3. A seta aponta para a dependência. A API não conhece o site, salvo pelo link de redefinição de senha.*

| Se cair | O que para | O que continua |
|---|---|---|
| Banco | Tudo o que usa a API | Só a casca do site |
| API | Leitura e gravação | O site abre e mostra a falha |
| Storage | Envio, remoção e exibição de fotos | Busca, dados do anúncio e propostas |
| SMTP | E-mails, inclusive **a recuperação de senha** | Avisos no site e todo o resto |
| Google Maps | O mapa | Bairro, cidade e coordenadas digitadas |

O comportamento do site nesta tabela é o projetado no DAS do frontend. Ainda não foi testado.

### 2.3 Quem é dono de quê

| Assunto | Dono | A outra parte |
|---|---|---|
| Regra de negócio e valor válido | Backend | O site repete a validação só para responder mais rápido |
| Permissão | Backend | O site esconde o que a pessoa não pode fazer; isso não é segurança |
| Contrato e tipos de erro | Backend | O site gera os tipos e reage pelo `type` |
| Texto, aparência e acessibilidade | Frontend | A API devolve mensagens em português que podem ser mostradas |
| Rotas do site | Frontend | A API conhece uma só: a de redefinir a senha |
| Schema do banco | Backend | Nenhuma outra parte acessa o banco |

## 3. Como as partes conversam

| De → para | Protocolo | O que trafega | Autenticação |
|---|---|---|---|
| Navegador → nginx | HTTPS | Site e chamadas `/api` | JWT nas chamadas que exigem conta |
| nginx → API | HTTP, rede interna | As mesmas chamadas | Repassa o cabeçalho |
| API → PostgreSQL | JDBC | Dados | Usuário e senha |
| API → storage | API S3 | Envio e remoção de fotos | Chave de acesso |
| Navegador → storage | HTTPS | Download de fotos | Nenhuma: leitura pública |
| API → SMTP | SMTP | Avisos e links | Opcional; exigida em produção |
| Navegador → Google Maps | HTTPS | Mapa | Chave restrita ao domínio |

O contrato é o **OpenAPI em `/v3/api-docs`**. O site guarda uma cópia versionada e gera os tipos dela
([ADR-008 do frontend](https://github.com/felipe11dias/corretoria-social-front/blob/main/docs/adr/ADR-008-contrato-openapi-versionado.md)).
Mudança incompatível pede acerto nos dois repositórios.

### 3.1 O que precisa combinar

São valores definidos em lugares diferentes. Se um lado mudar sozinho, algo quebra sem erro de compilação.

| Combinação | No backend | No frontend |
|---|---|---|
| Página de senha nova | `PASSWORD_RESET_URL` | Rota `/redefinir-senha`, que lê `#token=` |
| Endereço das fotos | `STORAGE_PUBLIC_BASE_URL` | Origem liberada na política de conteúdo (CSP) |
| Tamanho da foto | 5 MB por arquivo, 25 MB por requisição | `client_max_body_size` do nginx, que por padrão é **1 MB** |
| Fuso das datas | Datas sem fuso, em `LocalDateTime` | Fuso informado no `config.json` |
| Prefixo dos erros | `PROBLEM_BASE_URI` | Lê só o final do `type`, então tolera a mudança |
| Endereço público | Cabeçalhos de proxy, **hoje não tratados** | nginx envia `Host` e `X-Forwarded-*` |

## 4. Fluxos que atravessam o sistema

### 4.1 Publicar um anúncio com fotos

```mermaid
sequenceDiagram
  actor R as Corretor
  participant W as Site
  participant A as API
  participant B as PostgreSQL
  participant S as Storage
  R->>W: preenche as etapas e publica
  W->>A: POST /listings
  A->>B: grava, já no ar
  A-->>W: 201 com o id
  loop cada foto
    W->>A: POST /listings/{id}/photos
    A->>S: guarda o arquivo
    A->>B: guarda a chave
    A-->>W: 201 com a URL
  end
  W->>S: baixa as fotos direto
```

*Figura 4. O anúncio fica público antes das fotos. Se uma falhar, as outras seguem.*

### 4.2 Avisar quem procura

```mermaid
sequenceDiagram
  participant A as API
  participant B as PostgreSQL
  participant E as SMTP
  actor C as Cliente
  participant W as Site
  Note over A: depois do commit do anúncio
  A->>B: busca as procuras compatíveis
  A->>B: grava um aviso por cliente
  A->>E: envia o e-mail
  E-->>C: e-mail
  W->>A: GET /notifications, de tempos em tempos
  A-->>W: aviso com o id do anúncio
  W-->>C: abre o anúncio
```

*Figura 5. O aviso no site é a fonte de verdade. Não há tempo real: o site consulta.*

### 4.3 Recuperar a senha

```mermaid
sequenceDiagram
  actor P as Pessoa
  participant W as Site
  participant A as API
  participant E as SMTP
  P->>W: informa o e-mail
  W->>A: POST /auth/password-recovery
  A-->>W: 202, exista ou não a conta
  A->>E: link com o token, válido por 30 minutos
  E-->>P: e-mail
  P->>W: abre o link em /redefinir-senha
  W->>A: POST /auth/password-reset
  A-->>W: 204 e todas as sessões caem
  W-->>P: volta para entrar
```

*Figura 6. É o único fluxo em que a API precisa saber um endereço do site.*

### 4.4 Apoiar ou assinar o destaque

```mermaid
sequenceDiagram
  actor P as Pessoa
  participant W as Site
  participant A as API
  participant X as Banco da pessoa
  actor D as Administrador
  P->>W: doa ou assina
  W->>A: POST /donations ou /subscriptions
  A-->>W: PENDING, chave Pix e referência
  P->>X: paga por fora
  D->>D: confere o recebimento
  D->>W: confirma
  W->>A: PATCH …/status
  A-->>P: aviso e destaque ou apoio no ar
```

*Figura 7. Nenhuma parte do sistema fala com o banco.*

## 5. Segurança de ponta a ponta

| Camada | Proteção | Situação |
|---|---|---|
| Transporte | HTTPS no nginx **e** no endereço das fotos | 🔵 |
| Navegador | CSP restritiva, sem HTML vindo de usuário | 🔵 |
| Sessão | JWT em `sessionStorage`, uma hora, sem renovação | 🟢 emissão · 🔵 uso no site |
| Entrada | Limite de requisições por IP e de tentativas de login | **Não existe em nenhuma parte** |
| API | Papel e posse conferidos em cada chamada | 🟢 |
| Banco | `CHECK` e `UNIQUE` para as regras principais | 🟢 |
| Segredos | Variáveis de ambiente; nada secreto no site | 🟢, com padrões públicos a trocar |

**Rede em produção.** Só o nginx e a leitura das fotos precisam ser públicos. Banco, console do storage, Swagger e
`/actuator` devem ficar na rede interna. O Compose atual publica essas portas porque serve ao desenvolvimento.

**Dados pessoais.** A plataforma guarda nome, e-mail, endereço e o que a pessoa procura. O Google recebe o IP de quem vê o
mapa. Política de privacidade, base legal e prazo de guarda: _A definir com stakeholders._

## 6. Dados

| Dado | Onde fica | Quem grava | Quem lê |
|---|---|---|---|
| Domínio inteiro | PostgreSQL | API | API |
| Arquivo da foto | Storage | API | Navegador |
| Chave da foto | PostgreSQL | API | API, que monta a URL |
| Token e rascunho de anúncio | `sessionStorage` | Site | Site |
| Tema | `localStorage` | Site | Site |
| Valor recebido por Pix | Banco de quem recebe | Fora do sistema | Administrador |

- O PostgreSQL é a fonte de verdade. O site não guarda cópia dos dados entre telas.
- Banco e storage não têm transação comum. **Precisam de cópia de segurança em conjunto**: uma restauração só do banco
  apontaria para fotos que não existem. Política de backup: _A definir com stakeholders._
- Excluir a conta apaga os registros, mas hoje **deixa os arquivos das fotos** no storage.

O modelo de tabelas está na [seção 5 do DAS do backend](DAS-corretoria-backend.md#5-dados).

## 7. Ambientes e entrega

**Desenvolvimento**

| Porta | Serviço | Sobe com |
|---|---|---|
| 5173 | Site 🔵 | Servidor do Angular, que encaminha `/api` |
| 6006 | Storybook 🔵 | Repositório do frontend |
| 8080 | API | `docker compose up`, no backend |
| 5432 | PostgreSQL | idem |
| 9000, 9001 | Fotos e console do storage | idem |
| 8025 | E-mails de teste | idem |

Hoje cada repositório sobe a sua parte. Não há um Compose com tudo.

**Produção:** hospedagem, domínio, certificado, storage e SMTP: _A definir com stakeholders._ Os contêineres não dependem
de provedor.

**Entrega**

| | Backend | Frontend |
|---|---|---|
| Artefato | Imagem `corretoria-api` | Imagem nginx com os arquivos do site 🔵 |
| CI | **Não existe** | GitHub Actions, na Etapa 1 🔵 |
| Versão | `pom.xml` e tag da imagem | 🔵 |

**Ordem de publicação.** Mudança que só acrescenta ao contrato: backend primeiro, site depois. Mudança que quebra: publicar
os dois juntos ou criar `/api/v2`.

## 8. Atributos de qualidade

| Atributo | Estado |
|---|---|
| Disponibilidade, SLA, RTO e RPO | _A definir com stakeholders_ |
| Tempo de resposta e volume | _A definir com stakeholders._ Sem teste de carga |
| Escala | A API não guarda sessão e pode ter mais de uma instância; não testado |
| Acessibilidade | Meta WCAG 2.2 AA, no frontend |
| Observabilidade | Log e Actuator na API; `ErrorHandler` planejado no site. Sem central nem alertas |
| Testes | 396 na suíte do backend e 251 cenários da Fase 2 contra a infraestrutura. **Nenhum teste une site e API** |

## 9. Situação e caminho até a produção

```mermaid
flowchart LR
  a["Backend<br/>Fases 1 e 2 🟢"] --> c["Ajustes de<br/>integração 🔵"]
  b["Protótipos<br/>do site 🟢"] --> d["Site, Etapas<br/>1 a 8 🔵"]
  c --> d
  d --> e["Entrega final contra<br/>o backend real 🔵"]
  e --> f["Produção 🔵"]
```

*Figura 8. As etapas do site estão no DAS do frontend.*

| Pendência que envolve as duas partes | Com quem | Até |
|---|---|---|
| Atualizar no frontend a descrição das listas: agora há **uma** forma de página, com `_embedded` | Frontend | Etapa 1 |
| Enviar o fuso nas datas | Backend | Etapa 1 |
| Marcar os campos obrigatórios das respostas | Backend | Etapa 1 |
| Aceitar fotos de 5 MB no nginx | Frontend | Etapa 1 |
| Tratar cabeçalhos de proxy na API | Backend | Etapa 1 |
| Enviar a documentação do frontend à `main` | Frontend | Etapa 1 |
| Apagar os arquivos de fotos ao excluir a conta | Backend | Etapa 4 |
| Decidir onde fica o limite de requisições: nginx ou API | As duas | Produção |
| Criar um Compose com site e API para os testes de ponta a ponta | As duas | Etapa 9 |

As pendências internas estão na [seção 7 do DAS do backend](DAS-corretoria-backend.md#7-situação-e-pendências) e no DAS do
frontend.

## 10. Riscos de integração

| Risco | Efeito | Resposta |
|---|---|---|
| Site e API nunca rodaram juntos | Surpresas concentradas no fim | Testar contra a API real desde a Etapa 1 |
| Contrato muda sem o site saber | Tela quebrada em produção | Tipos gerados e conferidos no CI do site |
| Horários três horas errados | Datas incorretas para quem está no Brasil | Fuso na API; até lá, configuração no site |
| nginx recusa foto acima de 1 MB | Envio falha com `413`, fora do formato de erro da API | Ajustar `client_max_body_size` |
| Links HATEOAS com endereço interno | Navegação quebrada para quem segue os links | O site não os segue; tratar os cabeçalhos na API |
| Site em HTTPS com fotos em HTTP | O navegador pode bloquear as imagens | Certificado também no storage |
| Token acessível a script | Uso indevido por até uma hora | CSP; avaliar cookie `HttpOnly` |
| Documentos nos dois repositórios divergem | Decisão tomada sobre informação antiga | Regra da seção 11 |

## 11. Governança

- **Decisão que afeta uma parte** vira ADR no repositório dela.
- **Decisão que muda a relação entre as partes** vira ADR no repositório que fornece o contrato, e este DAS é atualizado na
  mesma mudança.
- **Se os documentos divergirem**, vale o código com seus testes. Entre documentos, vale o DAS da parte sobre este.
- Este DAS fica no backend porque é ele que publica o contrato.

ADRs que definem a relação entre as partes:

| Decisão | Backend | Frontend |
|---|---|---|
| Contrato | [ADR-007](../adr/ADR-007-rest-versionado-com-hateoas.md) | [ADR-008](https://github.com/felipe11dias/corretoria-social-front/blob/main/docs/adr/ADR-008-contrato-openapi-versionado.md) |
| Erros | [ADR-006](../adr/ADR-006-erros-em-problemdetail.md) | [ADR-008](https://github.com/felipe11dias/corretoria-social-front/blob/main/docs/adr/ADR-008-contrato-openapi-versionado.md) |
| Sessão e papéis | [ADR-004](../adr/ADR-004-jwt-sem-estado-com-versao.md), [ADR-005](../adr/ADR-005-autorizacao-por-papel-e-posse.md) | [ADR-010](https://github.com/felipe11dias/corretoria-social-front/blob/main/docs/adr/ADR-010-sessao-jwt-e-papeis.md) |
| Mesma origem | — | [ADR-011](https://github.com/felipe11dias/corretoria-social-front/blob/main/docs/adr/ADR-011-spa-em-nginx-na-mesma-origem.md) |
| Fotos | [ADR-009](../adr/ADR-009-fotos-em-storage-s3.md) | [ADR-011](https://github.com/felipe11dias/corretoria-social-front/blob/main/docs/adr/ADR-011-spa-em-nginx-na-mesma-origem.md) |
| Localização e mapa | [ADR-012](../adr/ADR-012-busca-e-raio-em-jpql.md) | [ADR-012](https://github.com/felipe11dias/corretoria-social-front/blob/main/docs/adr/ADR-012-google-maps.md) |
| Avisos | [ADR-011](../adr/ADR-011-notificacao-no-site-como-fonte.md) | — |

## 12. Histórico

| Data | Versão | Alteração | Autor |
|---|---|---|---|
| 30/12/2026 | 1.0 | Primeira versão, com a API 1.1.0 e o DAS do frontend 1.3 | Felipe Dias Mac Dowell |
