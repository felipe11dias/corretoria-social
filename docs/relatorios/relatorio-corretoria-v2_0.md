# Relatório Técnico: Corretoria Fase 2

**Autor:** Felipe Dias Mac Dowell
**Data:** 29/12/2026
**Versão da aplicação:** 1.1.0, migrations até a `V16`

A Fase 2 está concluída: os cinco clusters previstos estão implementados, e todos os retornos que a
API declara para eles foram exercitados contra a infraestrutura real. O sistema ainda não está
pronto para produção; o que falta está em [Limitações](#limitações).

Este relatório fecha a sprint 2.F. O planejamento e as diferenças em relação a ele estão nos
[requisitos da Fase 2](../requisitos/requisitos-corretoria-v2_0.md).

## O que foi entregue

| Entrega | Conteúdo | Migrations |
|---|---|---|
| A: anúncios | Imóveis e veículos, fotos em storage S3, catálogo público com filtros e busca por raio | `V6` |
| B: busca salva e notificações | Alerta privado, vitrine de procura, casamento assíncrono, aviso in-app e por e-mail | `V7`, `V11` |
| C: propostas | Negociação nas duas direções, com thread de mensagens | `V8` |
| D: social | Avaliações, favoritos, seguidores e mural com comentários e curtidas | `V9` |
| E: moderação | Denúncia e fila de decisão do administrador | `V10`, `V12` |
| Fora dos clusters | Doações com ranking, destaque pago do corretor e recuperação de senha | `V13` a `V16` |

## Decisões de implementação

As decisões de produto estão na seção 11 dos requisitos. Estas surgiram durante a construção:

| Decisão | Motivo |
|---|---|
| Evento de domínio carrega só o id, consumido após o commit e em outra thread | Quem publica não espera a varredura das buscas salvas, e quem consome lê o estado gravado |
| Pacote `event` com três regras próprias de ArchUnit | Impede que uma entidade viaje dentro do evento e chegue desanexada à outra thread |
| Notificação in-app é a fonte de verdade; o e-mail é complementar | Falha de SMTP não pode desfazer a operação nem perder o aviso |
| Direção da proposta deduzida da posse do anúncio | Ninguém consegue se declarar do lado errado da negociação |
| Avaliação, favorito, seguir e curtida com `PUT` e `UNIQUE` no banco | Repetir a chamada depois de uma falha de rede não duplica nada |
| Anúncio fora do ar responde `404`, e não `403`, a quem não é o dono | `403` confirmaria que o anúncio existe |
| Raio calculado em JPQL, sem consulta nativa nem extensão | Mantém as consultas portáveis e verificadas pelo Hibernate |
| Pagamento conferido pelo administrador | A API registra o pedido, mas não movimenta dinheiro |
| Versão do token gravada no usuário e no JWT | Trocar a senha derruba as sessões abertas sem guardar estado de sessão |

## Verificação

Executada em 29/12/2026.

| Verificação | Resultado |
|---|---|
| Suíte automatizada | 393 testes, 0 falhas |
| Regras de arquitetura | 36, 0 violações |
| Pilha do Docker Compose com banco vazio | API, PostgreSQL 16, MinIO e Mailpit no ar |
| Migrations | `V1` a `V16` aplicadas; Hibernate validou o schema |
| Matriz da Fase 2 | 251 de 251 cenários conformes, em 186 pares (endpoint, retorno) |
| Retornos declarados no OpenAPI sem cenário | Nenhum, somadas as matrizes das duas fases |
| Log da aplicação durante a coleta | Nenhum erro |

As [evidências da Fase 2](../evidencias/fase-2/000-resumo.md) trazem a transcrição de cada cenário.
Além do status, a coleta conferiu efeitos: a foto baixada é idêntica à enviada, o anúncio
compatível gera aviso e e-mail, a senha nova derruba o token antigo e o quarto pedido de
recuperação na mesma hora não envia e-mail.

Para repetir a coleta, suba a pilha com banco vazio e execute o script, que falha se algum retorno
declarado ficar sem cenário:

```bash
python docs/evidencias/fase-2/coletar.py
```

## Defeitos encontrados

Os três primeiros só aparecem com PostgreSQL real, porque os testes usam repositórios simulados:

| Defeito | Correção |
|---|---|
| Busca do catálogo respondia `500`: `lower()` sobre parâmetro nulo falha no PostgreSQL | Critério normalizado em Java, `lower` só na coluna |
| Filtro por data nula falhava, porque o PostgreSQL não infere o tipo | `cast` explícito na consulta |
| Envio de foto devolvia `id` nulo, porque `save()` em entidade com id é `merge` | `flush()` sobre a entidade gerenciada |
| Anúncio pausado abria por id para qualquer visitante | `404` para quem não é o dono nem administrador |
| Dez listas devolviam a página no formato interno do Spring, e não em HATEOAS como as demais | Todas em `PagedModel`, com regra de ArchUnit que impede a volta |
| Recuperação de senha sem limite, e token antigo válido após a troca | Limite por conta e versão de token |

A coleta desta sprint encontrou só erros de documentação no OpenAPI, já corrigidos:

- Marcar notificação como lida, decidir proposta e escrever no thread declaravam `404` para id
  inexistente. A API responde `403`, igual a um recurso alheio, e assim não revela se o id existe.
- Comentar uma publicação não declarava o `400` de conteúdo vazio.

## Limitações

**Antes de produção:**

- Não há CI nem teste automatizado contra banco, storage ou SMTP reais. O script de coleta cobre
  essa lacuna só quando alguém o executa.
- Não há limite de requisições por IP; isso fica para o proxy ou gateway.
- Não há gateway de pagamento, e o preço do plano é um valor de exemplo.
- As migrations `V2` e `V3` criam usuários com senha conhecida, e `JWT_SECRET` tem valor padrão.

**Não verificado:** a coleção Postman não foi executada no *Runner*, e não houve teste de carga nem
envio por um SMTP de produção.

## Fechamento da sprint 2.F

- [x] Suíte verde, com a contagem de regras de ArchUnit conferida
- [x] Aplicação sobe com banco vazio e aplica todas as migrations
- [x] Evidência por par (endpoint, retorno) nos cinco clusters
- [x] Divergências entre documentação e comportamento corrigidas
- [x] README, OpenAPI e requisitos refletem o estado atual
