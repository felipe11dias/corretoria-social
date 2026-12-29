-- Assinatura do corretor e destaque pago.
--
-- A assinatura e pre-paga e nao renova sozinha: cada pedido compra um periodo, e o periodo so
-- comeca quando o administrador confirma o pagamento.
--
-- users.highlighted_until e o resultado, e nao a fonte: a pergunta "este corretor esta em
-- destaque agora?" e feita a cada anuncio listado, e responde-la pela tabela de assinaturas
-- custaria uma consulta por cartao. Quem escreve nela e so a ativacao ou o cancelamento.

CREATE TABLE realtor_subscriptions (
    id              BIGINT        GENERATED ALWAYS AS IDENTITY,
    realtor_id      BIGINT        NOT NULL,
    price           NUMERIC(10,2) NOT NULL,
    period_in_days  INTEGER       NOT NULL,
    status          VARCHAR(20)   NOT NULL,
    starts_at       TIMESTAMP,
    ends_at         TIMESTAMP,
    created_at      TIMESTAMP     NOT NULL,
    last_updated_at TIMESTAMP     NOT NULL,
    created_by      VARCHAR(255),
    last_updated_by VARCHAR(255),
    CONSTRAINT pk_realtor_subscriptions                 PRIMARY KEY (id),
    CONSTRAINT fk_realtor_subscriptions_users           FOREIGN KEY (realtor_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_realtor_subscriptions_price_positive  CHECK (price > 0),
    CONSTRAINT ck_realtor_subscriptions_period_positive CHECK (period_in_days > 0),
    CONSTRAINT ck_realtor_subscriptions_status          CHECK (status IN ('PENDING', 'ACTIVE', 'CANCELED')),
    CONSTRAINT ck_realtor_subscriptions_period          CHECK (
        status <> 'ACTIVE' OR (starts_at IS NOT NULL AND ends_at > starts_at))
);

CREATE INDEX idx_realtor_subscriptions_realtor_id        ON realtor_subscriptions (realtor_id);
CREATE INDEX idx_realtor_subscriptions_status_created_at ON realtor_subscriptions (status, created_at);

-- Um pedido em aberto por corretor: dois pendentes seriam duas cobrancas do mesmo periodo.
CREATE UNIQUE INDEX uk_realtor_subscriptions_pending_realtor_id
    ON realtor_subscriptions (realtor_id) WHERE status = 'PENDING';

ALTER TABLE users ADD COLUMN highlighted_until TIMESTAMP;

CREATE INDEX idx_users_highlighted_until ON users (highlighted_until) WHERE highlighted_until IS NOT NULL;
