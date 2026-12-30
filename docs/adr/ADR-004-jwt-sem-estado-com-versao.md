# ADR-004: JWT sem sessão, com versão do token

| Campo | Valor |
|---|---|
| **Status** | Aceita |
| **Data** | 25/07/2026; versão do token em 29/12/2026 |
| **Decisor** | Felipe Dias Mac Dowell |

## Contexto

A API atende um site separado e não guarda sessão no servidor. Um JWT comum continua válido até vencer, mesmo depois de
a pessoa trocar a senha. Quem roubou o token manteria o acesso.

## Decisão

- O login devolve um **JWT assinado em HS256**, válido por uma hora, sem renovação.
- O token leva login, datas e **versão** (`ver`). Papéis e dados pessoais ficam fora, porque o conteúdo é legível.
- A cada requisição, o filtro recarrega o usuário e os papéis do banco e compara a versão com `users.token_version`.
- Trocar ou redefinir a senha avança a versão e **derruba todos os tokens já emitidos**. O único caminho é
  `User.changePassword`.
- Senhas são guardadas em BCrypt. O token de redefinição é guardado só como *hash*, vale 30 minutos e serve uma vez.
- Pedir redefinição responde sempre `202`, inclusive acima do limite de três links por hora. O link é gerado em outra
  *thread*, para que o tempo de resposta não revele quem tem conta.

## Alternativas descartadas

- **Sessão no servidor com cookie.** Pediria proteção contra CSRF e guardaria estado no servidor.
- **Papéis dentro do token.** Uma revogação só valeria quando o token vencesse.
- **Lista de tokens revogados.**† Guarda estado por token. A versão guarda um número por usuário.
- **Provedor de identidade externo.**† Mais uma peça para operar, sem necessidade atual de login único.

## Consequências

**Ganhos**
- Qualquer instância atende qualquer requisição.
- Revogar um papel vale na requisição seguinte.

**Custos**
- Cada requisição autenticada consulta o banco.
- Sem renovação, a pessoa entra de novo a cada hora.
- Não há saída no servidor: sair é apagar o token no cliente.
- O segredo é único e simétrico. Trocá-lo derruba todas as sessões.
- `JWT_SECRET` tem valor padrão público.

**Ações**
- Definir `JWT_SECRET` próprio em produção.
- Avaliar cookie `HttpOnly` ou renovação, pedido pelo frontend na
  [ADR-010 de lá](https://github.com/felipe11dias/corretoria-social-front/blob/main/docs/adr/ADR-010-sessao-jwt-e-papeis.md).

## Fontes

- [`JwtService`](../../src/main/java/com/corretoria/security/JwtService.java), [`JwtAuthenticationFilter`](../../src/main/java/com/corretoria/security/JwtAuthenticationFilter.java) e
  [`PasswordRecoveryService`](../../src/main/java/com/corretoria/service/PasswordRecoveryService.java)
- [requisitos da Fase 1](../requisitos/requisitos-corretoria-v1_0.md), decisão "JWT stateless"; [relatório da Fase 2](../relatorios/relatorio-corretoria-v2_0.md),
  "Decisões de implementação"

## Histórico

- **30/12/2026:** registrada como Aceita, a partir do código e dos relatórios.
