-- Versao dos tokens JWT do usuario.
--
-- O JWT nao e guardado no banco, entao nao ha o que apagar quando a senha muda. O token leva a
-- versao vigente na emissao, e trocar a senha avanca este numero: os anteriores deixam de valer.

ALTER TABLE users ADD COLUMN token_version INTEGER NOT NULL DEFAULT 0;

ALTER TABLE users
    ADD CONSTRAINT ck_users_token_version CHECK (token_version >= 0);
