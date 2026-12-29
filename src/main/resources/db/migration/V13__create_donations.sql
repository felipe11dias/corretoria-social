-- Doacoes a quem mantem a plataforma.
--
-- Nao ha provedor de pagamento: a doacao nasce PENDING, com uma instrucao de Pix, e o
-- administrador a confirma depois de conferir o recebimento. So a confirmada conta.
--
-- donor_id aceita nulo por causa do ON DELETE SET NULL: quem exclui a conta sai da lista de
-- apoiadores, mas o valor recebido continua no total.

CREATE TABLE donations (
    id               BIGINT        GENERATED ALWAYS AS IDENTITY,
    donor_id         BIGINT,
    amount           NUMERIC(10,2) NOT NULL,
    publicly_visible BOOLEAN       NOT NULL,
    status           VARCHAR(20)   NOT NULL,
    confirmed_at     TIMESTAMP,
    created_at       TIMESTAMP     NOT NULL,
    last_updated_at  TIMESTAMP     NOT NULL,
    created_by       VARCHAR(255),
    last_updated_by  VARCHAR(255),
    CONSTRAINT pk_donations                 PRIMARY KEY (id),
    CONSTRAINT fk_donations_users           FOREIGN KEY (donor_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_donations_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_donations_status          CHECK (status IN ('PENDING', 'CONFIRMED', 'CANCELED')),
    CONSTRAINT ck_donations_confirmed_at    CHECK ((status = 'CONFIRMED') = (confirmed_at IS NOT NULL))
);

CREATE INDEX idx_donations_donor_id ON donations (donor_id);

-- Fila do administrador e ranking de apoiadores por periodo.
CREATE INDEX idx_donations_status_created_at   ON donations (status, created_at);
CREATE INDEX idx_donations_status_confirmed_at ON donations (status, confirmed_at);
