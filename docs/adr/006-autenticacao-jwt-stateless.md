# ADR 006: Autenticação com JWT stateless

**Status:** aceito (29/11/2026; revisado em 30/11/2026 na implementação)

## Contexto

A API precisa identificar o usuário em cada requisição sem sessão no servidor, para que a aplicação possa rodar em mais de uma instância e os testes sejam simples. O app é pessoal e o usuário costuma abrir mais de uma aba.

## Decisão

- **Senha**: BCrypt (`at.favre.lib:bcrypt`) com custo 12. Senha de 8 caracteres a 72 **bytes** em UTF-8, que é o que o algoritmo considera (acentos ocupam 2 bytes); o excedente seria ignorado em silêncio.
- **Token**: JWT HS256 (`jjwt`), claims `sub` = id do usuário, `iss` = `kanban-forense`, `iat`, `exp`. Validade de 8 h (`JWT_EXPIRACAO_MINUTOS`), sem refresh token. Ao expirar, o usuário faz login de novo.
- **Segredo**: `JWT_SEGREDO` em Base64, com pelo menos 32 bytes. A aplicação não sobe sem ele.
- **Transporte**: header `Authorization: Bearer`. O `FiltroJwt`, em `/api/*`, valida assinatura, emissor e expiração e, se tudo estiver certo, guarda o id do usuário na requisição. Ele **não bloqueia** nada: quem responde `401 NAO_AUTENTICADO` é a rota, ao pedir `Requisicao.usuarioId()` sem usuário. Rotas públicas (`/auth/*`, `/saude`) simplesmente não pedem, e não existe uma lista de exceções no filtro que possa ficar desatualizada.
- **Armazenamento no front**: `localStorage`, para valer em todas as abas. Qualquer `401` limpa o token e leva ao login.
- **Login**: a mesma resposta (`401 CREDENCIAIS_INVALIDAS`) para e-mail inexistente e senha errada. Quando o e-mail não existe, o BCrypt roda contra um hash fixo para o tempo de resposta não denunciar quais e-mails estão cadastrados.

## Consequências

- Sem estado de sessão no servidor e sem CSRF, já que o token não vai em cookie.
- `localStorage` é legível por JavaScript, então um XSS vazaria o token. A mitigação é não usar `dangerouslySetInnerHTML` e servir o front com `Content-Security-Policy`.
- Não há revogação antes do `exp`. É aceitável para um app pessoal com validade de 8 h.
