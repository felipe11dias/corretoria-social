# Evidências da Fase 2

Coletadas em 29/12/2026 20:02 por [`coletar.py`](coletar.py), contra a pilha do
Docker Compose com banco recém-criado: PostgreSQL, MinIO e Mailpit reais.

Cada grupo tem um arquivo com a transcrição completa das requisições e respostas. Tokens e
senhas foram omitidos.

**Resultado:** 251 de 251 cenários conformes, cobrindo 186 pares (endpoint, retorno).
**Pares do OpenAPI sem cenário:** 0.

Em cada linha, o `type` é o do ProblemDetail. ✔ indica que o efeito ou o conteúdo da resposta
também foi conferido, além do status.

## Cluster A: anúncios

Transcrição: [`AN-anuncios.txt`](AN-anuncios.txt)

| # | Endpoint | Cenário | Status | `type` | Resultado |
|---|---|---|---:|---|---|
| AN01 | `POST /listings` | Corretor publica imóvel | 201 | — | ✅ ✔ |
| AN02 | `POST /listings` | Corretor publica veículo | 201 | — | ✅ |
| AN03 | `POST /listings` | Campos obrigatórios ausentes | 400 | `validation-error` | ✅ |
| AN04 | `POST /listings` | Veículo para alugar | 400 | `invalid-listing` | ✅ |
| AN05 | `POST /listings` | Detalhamento fora do tipo | 400 | `invalid-listing` | ✅ |
| AN06 | `POST /listings` | Cliente tenta publicar | 403 | `access-denied` | ✅ |
| AN07 | `POST /listings` | Administrador tenta publicar | 403 | `access-denied` | ✅ |
| AN08 | `GET /listings` | Catálogo sem token | 200 | — | ✅ ✔ |
| AN09 | `GET /listings` | Filtros combinados com raio | 200 | — | ✅ ✔ |
| AN10 | `GET /listings` | Raio que não alcança anúncio algum | 200 | — | ✅ ✔ |
| AN11 | `GET /listings` | Raio sem coordenada | 400 | `invalid-field-format` | ✅ |
| AN12 | `GET /listings` | Visitante filtra anúncios pausados | 403 | `forbidden-operation` | ✅ |
| AN13 | `GET /listings/{id}` | Visitante abre anúncio ativo | 200 | — | ✅ |
| AN14 | `GET /listings/{id}` | Id inexistente | 404 | `resource-not-found` | ✅ |
| AN15 | `PUT /listings/{id}` | Dono atualiza | 200 | — | ✅ ✔ |
| AN16 | `PUT /listings/{id}` | Administrador atualiza anúncio alheio | 200 | — | ✅ |
| AN17 | `PUT /listings/{id}` | Campos obrigatórios ausentes | 400 | `validation-error` | ✅ |
| AN18 | `PUT /listings/{id}` | Detalhamento de outro tipo | 400 | `invalid-listing` | ✅ |
| AN19 | `PUT /listings/{id}` | Outro corretor | 403 | `access-denied` | ✅ |
| AN20 | `PUT /listings/{id}` | Id inexistente | 404 | `resource-not-found` | ✅ |
| AN21 | `POST /listings/{id}/photos` | Dono envia a primeira foto, que vira capa | 201 | — | ✅ ✔ |
| AN22 | `POST /listings/{id}/photos` | Dono envia a segunda foto | 201 | — | ✅ ✔ |
| AN23 | `POST /listings/{id}/photos` | Formato não suportado | 400 | `invalid-field-format` | ✅ |
| AN24 | `POST /listings/{id}/photos` | Outro corretor | 403 | `access-denied` | ✅ |
| AN25 | `POST /listings/{id}/photos` | Anúncio inexistente | 404 | `resource-not-found` | ✅ |
| AN26 | `PATCH /listings/{id}/photos/{photoId}/cover` | Dono troca a capa | 200 | — | ✅ |
| AN27 | `PATCH /listings/{id}/photos/{photoId}/cover` | Outro corretor | 403 | `access-denied` | ✅ |
| AN28 | `PATCH /listings/{id}/photos/{photoId}/cover` | Foto inexistente | 404 | `resource-not-found` | ✅ |
| AN29 | `DELETE /listings/{id}/photos/{photoId}` | Outro corretor | 403 | `access-denied` | ✅ |
| AN30 | `DELETE /listings/{id}/photos/{photoId}` | Dono remove a capa | 204 | — | ✅ |
| AN31 | `GET /listings/{id}` | Efeito: a foto restante volta a ser a capa | 200 | — | ✅ ✔ |
| AN32 | `DELETE /listings/{id}/photos/{photoId}` | Foto inexistente | 404 | `resource-not-found` | ✅ |
| AN33 | `POST /listings/{id}/photos` | 21ª foto: limite de 20 por anúncio | 400 | `invalid-listing` | ✅ |
| AN34 | `PATCH /listings/{id}/status` | Dono pausa | 200 | — | ✅ ✔ |
| AN35 | `GET /listings/{id}` | Efeito: pausado responde 404 ao visitante | 404 | `resource-not-found` | ✅ |
| AN36 | `GET /listings/{id}` | Efeito: pausado abre para o dono | 200 | — | ✅ |
| AN37 | `GET /listings` | Efeito: pausado some do catálogo | 200 | — | ✅ ✔ |
| AN38 | `GET /listings` | Dono filtra os próprios pausados | 200 | — | ✅ ✔ |
| AN39 | `PATCH /listings/{id}/status` | Situação ausente | 400 | `validation-error` | ✅ |
| AN40 | `PATCH /listings/{id}/status` | Outro corretor | 403 | `access-denied` | ✅ |
| AN41 | `PATCH /listings/{id}/status` | Id inexistente | 404 | `resource-not-found` | ✅ |
| AN42 | `POST /listings` | Sem token | 401 | `missing-token` | ✅ |
| AN43 | `PUT /listings/{id}` | Sem token | 401 | `missing-token` | ✅ |
| AN44 | `PATCH /listings/{id}/status` | Sem token | 401 | `missing-token` | ✅ |
| AN45 | `POST /listings/{id}/photos` | Sem token | 401 | `missing-token` | ✅ |
| AN46 | `PATCH /listings/{id}/photos/{photoId}/cover` | Sem token | 401 | `missing-token` | ✅ |
| AN47 | `DELETE /listings/{id}/photos/{photoId}` | Sem token | 401 | `missing-token` | ✅ |
| AN48 | `POST /listings` | Publica anúncio compatível com a busca salva | 201 | — | ✅ |

## Cluster B: buscas salvas

Transcrição: [`BS-buscas-salvas.txt`](BS-buscas-salvas.txt)

| # | Endpoint | Cenário | Status | `type` | Resultado |
|---|---|---|---:|---|---|
| BS01 | `POST /saved-searches` | Cliente cria busca pública | 201 | — | ✅ |
| BS02 | `POST /saved-searches` | Cliente cria busca privada | 201 | — | ✅ |
| BS03 | `POST /saved-searches` | Campos obrigatórios ausentes | 400 | `validation-error` | ✅ |
| BS04 | `POST /saved-searches` | Critérios de veículo em busca de imóvel | 400 | `invalid-saved-search` | ✅ |
| BS05 | `POST /saved-searches` | Faixa de preço invertida | 400 | `invalid-saved-search` | ✅ |
| BS06 | `POST /saved-searches` | Corretor tenta criar | 403 | `access-denied` | ✅ |
| BS07 | `GET /saved-searches` | Cliente lista as próprias | 200 | — | ✅ ✔ |
| BS08 | `GET /saved-searches` | Corretor não tem buscas | 403 | `access-denied` | ✅ |
| BS09 | `GET /saved-searches/public` | Vitrine mostra só a pública | 200 | — | ✅ ✔ |
| BS10 | `PUT /saved-searches/{id}` | Dono atualiza | 200 | — | ✅ ✔ |
| BS11 | `PUT /saved-searches/{id}` | Campos obrigatórios ausentes | 400 | `validation-error` | ✅ |
| BS12 | `PUT /saved-searches/{id}` | Raio sem coordenada | 400 | `invalid-saved-search` | ✅ |
| BS13 | `PUT /saved-searches/{id}` | Outro cliente | 403 | `access-denied` | ✅ |
| BS14 | `PUT /saved-searches/{id}` | Id inexistente | 404 | `resource-not-found` | ✅ |
| BS15 | `POST /saved-searches` | Cliente cria busca para excluir | 201 | — | ✅ |
| BS16 | `DELETE /saved-searches/{id}` | Outro cliente | 403 | `access-denied` | ✅ |
| BS17 | `DELETE /saved-searches/{id}` | Dono exclui | 204 | — | ✅ |
| BS18 | `DELETE /saved-searches/{id}` | Efeito: excluída não existe mais | 404 | `resource-not-found` | ✅ |
| BS19 | `POST /saved-searches` | Sem token | 401 | `missing-token` | ✅ |
| BS20 | `GET /saved-searches` | Sem token | 401 | `missing-token` | ✅ |
| BS21 | `GET /saved-searches/public` | Sem token | 401 | `missing-token` | ✅ |
| BS22 | `PUT /saved-searches/{id}` | Sem token | 401 | `missing-token` | ✅ |
| BS23 | `DELETE /saved-searches/{id}` | Sem token | 401 | `missing-token` | ✅ |

## Cluster B: notificações

Transcrição: [`NO-notificacoes.txt`](NO-notificacoes.txt)

| # | Endpoint | Cenário | Status | `type` | Resultado |
|---|---|---|---:|---|---|
| NO01 | `GET /notifications` | Efeito: anúncio compatível gera aviso ao cliente | 200 | — | ✅ ✔ |
| NO02 | `PATCH /notifications/{id}/read` | Administrador tenta marcar aviso alheio | 403 | `access-denied` | ✅ |
| NO03 | `PATCH /notifications/{id}/read` | Destinatário marca como lida | 200 | — | ✅ ✔ |
| NO04 | `PATCH /notifications/{id}/read` | Id inexistente, recusado como alheio | 403 | `access-denied` | ✅ |
| NO05 | `PATCH /notifications/read` | Marca todas como lidas | 204 | — | ✅ |
| NO06 | `GET /notifications` | Efeito: contador zerado | 200 | — | ✅ ✔ |
| NO07 | `GET /notifications` | Sem token | 401 | `missing-token` | ✅ |
| NO08 | `PATCH /notifications/read` | Sem token | 401 | `missing-token` | ✅ |
| NO09 | `PATCH /notifications/{id}/read` | Sem token | 401 | `missing-token` | ✅ |

## Cluster C: propostas

Transcrição: [`PR-propostas.txt`](PR-propostas.txt)

| # | Endpoint | Cenário | Status | `type` | Resultado |
|---|---|---|---:|---|---|
| PR01 | `POST /proposals` | Cliente propõe sobre anúncio | 201 | — | ✅ ✔ |
| PR02 | `GET /notifications` | Efeito: corretor é avisado | 200 | — | ✅ ✔ |
| PR03 | `POST /proposals` | Corretor propõe a partir de busca pública | 201 | — | ✅ ✔ |
| PR04 | `POST /proposals` | Campos obrigatórios ausentes | 400 | `validation-error` | ✅ |
| PR05 | `POST /proposals` | Valor igual ao dobro do preço | 400 | `invalid-proposal` | ✅ |
| PR06 | `POST /proposals` | Corretor propõe sem busca pública | 400 | `invalid-proposal` | ✅ |
| PR07 | `POST /proposals` | Corretor usa busca privada | 400 | `invalid-proposal` | ✅ |
| PR08 | `POST /proposals` | Anúncio pausado | 400 | `invalid-proposal` | ✅ |
| PR09 | `POST /proposals` | Corretor propõe em anúncio de outro | 403 | `forbidden-operation` | ✅ |
| PR10 | `POST /proposals` | Anúncio inexistente | 404 | `resource-not-found` | ✅ |
| PR11 | `GET /proposals` | Lista só as próprias | 200 | — | ✅ ✔ |
| PR12 | `GET /proposals` | Terceiro não vê nenhuma | 200 | — | ✅ ✔ |
| PR13 | `GET /proposals/{id}` | Participante abre | 200 | — | ✅ |
| PR14 | `GET /proposals/{id}` | Terceiro | 403 | `access-denied` | ✅ |
| PR15 | `GET /proposals/{id}` | Administrador não tem acesso | 403 | `access-denied` | ✅ |
| PR16 | `GET /proposals/{id}` | Id inexistente, recusado como alheio | 403 | `access-denied` | ✅ |
| PR17 | `POST /proposals/{id}/messages` | Participante escreve no thread | 201 | — | ✅ ✔ |
| PR18 | `POST /proposals/{id}/messages` | Mensagem vazia | 400 | `validation-error` | ✅ |
| PR19 | `POST /proposals/{id}/messages` | Terceiro | 403 | `access-denied` | ✅ |
| PR20 | `POST /proposals/{id}/messages` | Id inexistente, recusado como alheio | 403 | `access-denied` | ✅ |
| PR21 | `PATCH /proposals/{id}/status` | Quem propôs tenta aceitar | 403 | `forbidden-operation` | ✅ |
| PR22 | `PATCH /proposals/{id}/status` | Terceiro | 403 | `access-denied` | ✅ |
| PR23 | `PATCH /proposals/{id}/status` | Contraparte aceita | 200 | — | ✅ ✔ |
| PR24 | `PATCH /proposals/{id}/status` | Segunda decisão | 400 | `invalid-proposal` | ✅ |
| PR25 | `PATCH /proposals/{id}/status` | Quem propôs retira | 200 | — | ✅ ✔ |
| PR26 | `PATCH /proposals/{id}/status` | Id inexistente, recusado como alheio | 403 | `access-denied` | ✅ |
| PR27 | `GET /proposals` | Sem token | 401 | `missing-token` | ✅ |
| PR28 | `POST /proposals` | Sem token | 401 | `missing-token` | ✅ |
| PR29 | `GET /proposals/{id}` | Sem token | 401 | `missing-token` | ✅ |
| PR30 | `PATCH /proposals/{id}/status` | Sem token | 401 | `missing-token` | ✅ |
| PR31 | `POST /proposals/{id}/messages` | Sem token | 401 | `missing-token` | ✅ |

## Cluster D: social

Transcrição: [`SO-social.txt`](SO-social.txt)

| # | Endpoint | Cenário | Status | `type` | Resultado |
|---|---|---|---:|---|---|
| SO01 | `GET /realtors/{id}` | Perfil público, sem dado de contato | 200 | — | ✅ ✔ |
| SO02 | `GET /realtors/{id}` | Cliente não tem perfil de corretor | 404 | `resource-not-found` | ✅ |
| SO03 | `PUT /realtors/{realtorId}/reviews` | Cliente que negociou avalia | 200 | — | ✅ |
| SO04 | `PUT /realtors/{realtorId}/reviews` | Avaliar de novo substitui a nota | 200 | — | ✅ ✔ |
| SO05 | `GET /realtors/{realtorId}/reviews` | Efeito: uma avaliação, média 3 | 200 | — | ✅ ✔ |
| SO06 | `PUT /realtors/{realtorId}/reviews` | Nota fora de 1 a 5 | 400 | `validation-error` | ✅ |
| SO07 | `PUT /realtors/{realtorId}/reviews` | Cliente que nunca negociou | 403 | `review-not-allowed` | ✅ |
| SO08 | `PUT /realtors/{realtorId}/reviews` | Corretor não avalia | 403 | `access-denied` | ✅ |
| SO09 | `PUT /realtors/{realtorId}/reviews` | Corretor inexistente | 404 | `resource-not-found` | ✅ |
| SO10 | `GET /realtors/{realtorId}/reviews/mine` | Consulta a própria avaliação | 200 | — | ✅ |
| SO11 | `GET /realtors/{realtorId}/reviews/mine` | Corretor inexistente | 404 | `resource-not-found` | ✅ |
| SO12 | `PUT /listings/{id}/favorite` | Cliente favorita | 200 | — | ✅ |
| SO13 | `PUT /listings/{id}/favorite` | Favoritar de novo é idempotente | 200 | — | ✅ |
| SO14 | `GET /favorites` | Efeito: um favorito | 200 | — | ✅ ✔ |
| SO15 | `PUT /listings/{id}/favorite` | Corretor não favorita | 403 | `access-denied` | ✅ |
| SO16 | `PUT /listings/{id}/favorite` | Anúncio inexistente | 404 | `resource-not-found` | ✅ |
| SO17 | `GET /favorites` | Corretor não tem favoritos | 403 | `access-denied` | ✅ |
| SO18 | `DELETE /listings/{id}/favorite` | Corretor não desfavorita | 403 | `access-denied` | ✅ |
| SO19 | `DELETE /listings/{id}/favorite` | Cliente desfavorita | 204 | — | ✅ |
| SO20 | `GET /favorites` | Efeito: lista vazia | 200 | — | ✅ ✔ |
| SO21 | `PUT /realtors/{id}/follow` | Cliente acompanha corretor | 200 | — | ✅ |
| SO22 | `GET /follows` | Efeito: um corretor acompanhado | 200 | — | ✅ ✔ |
| SO23 | `PUT /realtors/{id}/follow` | Corretor não acompanha | 403 | `access-denied` | ✅ |
| SO24 | `PUT /realtors/{id}/follow` | Corretor inexistente | 404 | `resource-not-found` | ✅ |
| SO25 | `GET /follows` | Corretor não tem lista | 403 | `access-denied` | ✅ |
| SO26 | `DELETE /realtors/{id}/follow` | Corretor não desfaz | 403 | `access-denied` | ✅ |
| SO27 | `DELETE /realtors/{id}/follow` | Cliente deixa de acompanhar | 204 | — | ✅ |
| SO28 | `POST /realtors/{realtorId}/posts` | Corretor publica no mural | 201 | — | ✅ |
| SO29 | `POST /realtors/{realtorId}/posts` | Publicação vazia | 400 | `validation-error` | ✅ |
| SO30 | `POST /realtors/{realtorId}/posts` | Mural de outro corretor | 403 | `access-denied` | ✅ |
| SO31 | `GET /realtors/{realtorId}/posts` | Visitante lê o mural | 200 | — | ✅ ✔ |
| SO32 | `PUT /posts/{postId}` | Dono edita | 200 | — | ✅ ✔ |
| SO33 | `PUT /posts/{postId}` | Edição vazia | 400 | `validation-error` | ✅ |
| SO34 | `PUT /posts/{postId}` | Administrador não edita | 403 | `access-denied` | ✅ |
| SO35 | `PUT /posts/{postId}/like` | Curte | 200 | — | ✅ |
| SO36 | `PUT /posts/{postId}/like` | Curtir de novo não soma | 200 | — | ✅ ✔ |
| SO37 | `PUT /posts/{postId}/like` | Publicação inexistente | 404 | `resource-not-found` | ✅ |
| SO38 | `DELETE /posts/{postId}/like` | Descurte | 200 | — | ✅ ✔ |
| SO39 | `DELETE /posts/{postId}/like` | Publicação inexistente | 404 | `resource-not-found` | ✅ |
| SO40 | `POST /posts/{postId}/comments` | Cliente comenta | 201 | — | ✅ |
| SO41 | `POST /posts/{postId}/comments` | Comentário vazio | 400 | `validation-error` | ✅ |
| SO42 | `POST /posts/{postId}/comments` | Publicação inexistente | 404 | `resource-not-found` | ✅ |
| SO43 | `DELETE /posts/{postId}/comments/{commentId}` | Comentário de outra pessoa | 403 | `access-denied` | ✅ |
| SO44 | `DELETE /posts/{postId}/comments/{commentId}` | Dono do mural exclui | 204 | — | ✅ |
| SO45 | `DELETE /posts/{postId}/comments/{commentId}` | Comentário inexistente | 404 | `resource-not-found` | ✅ |
| SO46 | `DELETE /posts/{postId}` | Publicação de outro corretor | 403 | `access-denied` | ✅ |
| SO47 | `DELETE /posts/{postId}` | Administrador exclui publicação | 204 | — | ✅ |
| SO48 | `DELETE /posts/{postId}` | Publicação inexistente | 404 | `resource-not-found` | ✅ |
| SO49 | `PUT /realtors/{realtorId}/reviews` | Sem token | 401 | `missing-token` | ✅ |
| SO50 | `GET /realtors/{realtorId}/reviews/mine` | Sem token | 401 | `missing-token` | ✅ |
| SO51 | `PUT /listings/{id}/favorite` | Sem token | 401 | `missing-token` | ✅ |
| SO52 | `DELETE /listings/{id}/favorite` | Sem token | 401 | `missing-token` | ✅ |
| SO53 | `GET /favorites` | Sem token | 401 | `missing-token` | ✅ |
| SO54 | `PUT /realtors/{id}/follow` | Sem token | 401 | `missing-token` | ✅ |
| SO55 | `DELETE /realtors/{id}/follow` | Sem token | 401 | `missing-token` | ✅ |
| SO56 | `GET /follows` | Sem token | 401 | `missing-token` | ✅ |
| SO57 | `POST /realtors/{realtorId}/posts` | Sem token | 401 | `missing-token` | ✅ |
| SO58 | `PUT /posts/{postId}` | Sem token | 401 | `missing-token` | ✅ |
| SO59 | `DELETE /posts/{postId}` | Sem token | 401 | `missing-token` | ✅ |
| SO60 | `PUT /posts/{postId}/like` | Sem token | 401 | `missing-token` | ✅ |
| SO61 | `DELETE /posts/{postId}/like` | Sem token | 401 | `missing-token` | ✅ |
| SO62 | `POST /posts/{postId}/comments` | Sem token | 401 | `missing-token` | ✅ |
| SO63 | `DELETE /posts/{postId}/comments/{commentId}` | Sem token | 401 | `missing-token` | ✅ |

## Cluster E: moderação

Transcrição: [`MO-moderacao.txt`](MO-moderacao.txt)

| # | Endpoint | Cenário | Status | `type` | Resultado |
|---|---|---|---:|---|---|
| MO01 | `POST /listings/{id}/reports` | Cliente denuncia | 201 | — | ✅ |
| MO02 | `GET /notifications` | Efeito: administrador é avisado | 200 | — | ✅ ✔ |
| MO03 | `GET /notifications` | Efeito: corretor denunciado não é avisado | 200 | — | ✅ ✔ |
| MO04 | `POST /listings/{id}/reports` | Motivo ausente | 400 | `validation-error` | ✅ |
| MO05 | `POST /listings/{id}/reports` | Denúncia do próprio anúncio | 403 | `forbidden-operation` | ✅ |
| MO06 | `POST /listings/{id}/reports` | Anúncio inexistente | 404 | `resource-not-found` | ✅ |
| MO07 | `POST /listings/{id}/reports` | Segunda denúncia em aberto | 409 | `duplicate-resource` | ✅ |
| MO08 | `GET /reports` | Administrador vê a fila | 200 | — | ✅ ✔ |
| MO09 | `GET /reports` | Cliente não vê a fila | 403 | `access-denied` | ✅ |
| MO10 | `PATCH /reports/{id}/status` | Situação ausente | 400 | `validation-error` | ✅ |
| MO11 | `PATCH /reports/{id}/status` | Cliente não decide | 403 | `access-denied` | ✅ |
| MO12 | `PATCH /reports/{id}/status` | Devolver para OPEN | 403 | `forbidden-operation` | ✅ |
| MO13 | `PATCH /reports/{id}/status` | Administrador acolhe | 200 | — | ✅ ✔ |
| MO14 | `GET /listings/{id}` | Efeito: o anúncio continua no ar | 200 | — | ✅ ✔ |
| MO15 | `PATCH /reports/{id}/status` | Segunda decisão | 403 | `forbidden-operation` | ✅ |
| MO16 | `PATCH /reports/{id}/status` | Denúncia inexistente | 404 | `resource-not-found` | ✅ |
| MO17 | `GET /reports/mine` | Denunciante acompanha, sem saber quem decidiu | 200 | — | ✅ ✔ |
| MO18 | `POST /listings/{id}/reports` | Sem token | 401 | `missing-token` | ✅ |
| MO19 | `GET /reports` | Sem token | 401 | `missing-token` | ✅ |
| MO20 | `GET /reports/mine` | Sem token | 401 | `missing-token` | ✅ |
| MO21 | `PATCH /reports/{id}/status` | Sem token | 401 | `missing-token` | ✅ |

## Apoio: doações e ranking

Transcrição: [`AP-apoio.txt`](AP-apoio.txt)

| # | Endpoint | Cenário | Status | `type` | Resultado |
|---|---|---|---:|---|---|
| AP01 | `POST /donations` | Cliente doa e quer aparecer | 201 | — | ✅ ✔ |
| AP02 | `POST /donations` | Doação sem aparecer no ranking | 201 | — | ✅ |
| AP03 | `POST /donations` | Doação a ser cancelada | 201 | — | ✅ |
| AP04 | `POST /donations` | Valor abaixo do mínimo | 400 | `validation-error` | ✅ |
| AP05 | `GET /supporters` | Efeito: pendente não entra no ranking | 200 | — | ✅ ✔ |
| AP06 | `GET /donations/mine` | Lista as próprias | 200 | — | ✅ ✔ |
| AP07 | `GET /donations` | Administrador vê a fila | 200 | — | ✅ ✔ |
| AP08 | `GET /donations` | Cliente não vê a fila | 403 | `access-denied` | ✅ |
| AP09 | `PATCH /donations/{id}/status` | Doador tenta confirmar | 403 | `forbidden-operation` | ✅ |
| AP10 | `PATCH /donations/{id}/status` | Doação de outra pessoa | 403 | `access-denied` | ✅ |
| AP11 | `PATCH /donations/{id}/status` | Doador cancela a pendente | 200 | — | ✅ |
| AP12 | `PATCH /donations/{id}/status` | Administrador confirma | 200 | — | ✅ |
| AP13 | `PATCH /donations/{id}/status` | Administrador confirma a doação oculta | 200 | — | ✅ |
| AP14 | `PATCH /donations/{id}/status` | Doação já concluída | 403 | `forbidden-operation` | ✅ |
| AP15 | `PATCH /donations/{id}/status` | Id inexistente | 404 | `resource-not-found` | ✅ |
| AP16 | `GET /supporters` | Efeito: ranking só com quem aceitou aparecer | 200 | — | ✅ ✔ |
| AP17 | `GET /supporters/summary` | Efeito: o total soma também a doação oculta | 200 | — | ✅ ✔ |
| AP18 | `POST /donations` | Sem token | 401 | `missing-token` | ✅ |
| AP19 | `GET /donations` | Sem token | 401 | `missing-token` | ✅ |
| AP20 | `GET /donations/mine` | Sem token | 401 | `missing-token` | ✅ |
| AP21 | `PATCH /donations/{id}/status` | Sem token | 401 | `missing-token` | ✅ |

## Assinaturas: destaque do corretor

Transcrição: [`AS-assinaturas.txt`](AS-assinaturas.txt)

| # | Endpoint | Cenário | Status | `type` | Resultado |
|---|---|---|---:|---|---|
| AS01 | `GET /subscriptions/plan` | Plano público | 200 | — | ✅ |
| AS02 | `POST /subscriptions` | Corretor pede destaque | 201 | — | ✅ ✔ |
| AS03 | `POST /subscriptions` | Cliente não assina | 403 | `access-denied` | ✅ |
| AS04 | `POST /subscriptions` | Segundo pedido pendente | 409 | `duplicate-resource` | ✅ |
| AS05 | `GET /subscriptions/mine` | Lista as próprias | 200 | — | ✅ ✔ |
| AS06 | `GET /subscriptions/mine` | Cliente não tem assinaturas | 403 | `access-denied` | ✅ |
| AS07 | `GET /subscriptions` | Administrador vê a fila | 200 | — | ✅ ✔ |
| AS08 | `GET /subscriptions` | Corretor não vê a fila | 403 | `access-denied` | ✅ |
| AS09 | `PATCH /subscriptions/{id}/status` | Corretor tenta ativar o próprio destaque | 403 | `forbidden-operation` | ✅ |
| AS10 | `PATCH /subscriptions/{id}/status` | Assinatura de outro corretor | 403 | `access-denied` | ✅ |
| AS11 | `GET /listings` | Efeito: sem pagamento não há destaque | 200 | — | ✅ ✔ |
| AS12 | `PATCH /subscriptions/{id}/status` | Administrador ativa | 200 | — | ✅ ✔ |
| AS13 | `GET /listings` | Efeito: anúncios do corretor em destaque | 200 | — | ✅ ✔ |
| AS14 | `PATCH /subscriptions/{id}/status` | Id inexistente | 404 | `resource-not-found` | ✅ |
| AS15 | `POST /subscriptions` | Sem token | 401 | `missing-token` | ✅ |
| AS16 | `GET /subscriptions` | Sem token | 401 | `missing-token` | ✅ |
| AS17 | `GET /subscriptions/mine` | Sem token | 401 | `missing-token` | ✅ |
| AS18 | `PATCH /subscriptions/{id}/status` | Sem token | 401 | `missing-token` | ✅ |

## Identidade: recuperação de senha e usuário atual

Transcrição: [`SE-senha.txt`](SE-senha.txt)

| # | Endpoint | Cenário | Status | `type` | Resultado |
|---|---|---|---:|---|---|
| SE01 | `GET /users/me` | Usuário atual | 200 | — | ✅ ✔ |
| SE02 | `GET /users/me` | Sem token | 401 | `missing-token` | ✅ |
| SE03 | `POST /auth/password-recovery` | E-mail inválido | 400 | `validation-error` | ✅ |
| SE04 | `POST /auth/password-recovery` | Conta inexistente: mesma resposta | 202 | — | ✅ |
| SE05 | `POST /auth/password-recovery` | Conta existente | 202 | — | ✅ |
| SE06 | `POST /auth/password-reset` | Campos ausentes | 400 | `validation-error` | ✅ |
| SE07 | `POST /auth/password-reset` | Link desconhecido | 400 | `invalid-password-reset-token` | ✅ |
| SE08 | `POST /auth/password-reset` | Confirmação divergente | 400 | `invalid-password` | ✅ |
| SE09 | `POST /auth/password-reset` | Redefine a senha | 204 | — | ✅ |
| SE10 | `POST /auth/password-reset` | Efeito: o link só funciona uma vez | 400 | `invalid-password-reset-token` | ✅ |
| SE11 | `GET /users/me` | Efeito: o token de acesso anterior foi derrubado | 401 | `missing-token` | ✅ |
| SE12 | `POST /auth/login` | Efeito: login com a senha nova | 200 | — | ✅ |
| SE13 | `POST /auth/login` | Efeito: a senha antiga não entra | 401 | `authentication-failed` | ✅ |
| SE14 | `POST /auth/password-recovery` | Pedido repetido: 202 mesmo acima do limite | 202 | — | ✅ |
| SE15 | `POST /auth/password-recovery` | Pedido repetido: 202 mesmo acima do limite | 202 | — | ✅ |
| SE16 | `POST /auth/password-recovery` | Pedido repetido: 202 mesmo acima do limite | 202 | — | ✅ |
| SE17 | `POST /auth/password-recovery` | Pedido repetido: 202 mesmo acima do limite | 202 | — | ✅ |
