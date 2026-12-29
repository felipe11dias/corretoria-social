-- Recurso relacionado a notificacao, em colunas proprias.
--
-- Ate aqui a notificacao so tinha a mensagem pronta, e quem a exibe precisava interpretar o
-- texto para montar link, titulo e preco. Sao dois grupos de colunas, com vidas diferentes:
--
--   * os ids sao o destino do link. ON DELETE SET NULL: quando o recurso some, some o link, e
--     nunca o aviso -- o historico pertence ao destinatario, nao ao anuncio;
--   * titulo, valor, situacao e nome sao fotografia do momento do fato, como a mensagem. Nao
--     acompanham mudancas posteriores do anuncio ou da proposta.
--
-- Tudo aceita nulo: cada tipo preenche so o que lhe cabe, e as notificacoes anteriores a esta
-- migration permanecem validas sem nenhum dos campos.

ALTER TABLE notifications
    ADD COLUMN listing_id         BIGINT,
    ADD COLUMN proposal_id        BIGINT,
    ADD COLUMN review_id          BIGINT,
    ADD COLUMN listing_report_id  BIGINT,
    ADD COLUMN actor_id           BIGINT,
    ADD COLUMN actor_name         VARCHAR(255),
    ADD COLUMN listing_title      VARCHAR(255),
    ADD COLUMN saved_search_title VARCHAR(255),
    ADD COLUMN amount             NUMERIC(15,2),
    ADD COLUMN proposal_status    VARCHAR(20),
    ADD CONSTRAINT fk_notifications_listings        FOREIGN KEY (listing_id) REFERENCES listings (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_notifications_proposals       FOREIGN KEY (proposal_id) REFERENCES proposals (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_notifications_reviews         FOREIGN KEY (review_id) REFERENCES reviews (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_notifications_listing_reports FOREIGN KEY (listing_report_id) REFERENCES listing_reports (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_notifications_actors          FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE SET NULL,
    ADD CONSTRAINT ck_notifications_amount_positive CHECK (amount IS NULL OR amount > 0),
    ADD CONSTRAINT ck_notifications_proposal_status CHECK (proposal_status IS NULL OR proposal_status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'WITHDRAWN'));

-- Sem indice, cada exclusao de anuncio, proposta ou usuario varreria a tabela inteira para
-- aplicar o SET NULL. Parciais porque a maioria das linhas tem a coluna nula.
CREATE INDEX idx_notifications_listing_id        ON notifications (listing_id) WHERE listing_id IS NOT NULL;
CREATE INDEX idx_notifications_proposal_id       ON notifications (proposal_id) WHERE proposal_id IS NOT NULL;
CREATE INDEX idx_notifications_review_id         ON notifications (review_id) WHERE review_id IS NOT NULL;
CREATE INDEX idx_notifications_listing_report_id ON notifications (listing_report_id) WHERE listing_report_id IS NOT NULL;
CREATE INDEX idx_notifications_actor_id          ON notifications (actor_id) WHERE actor_id IS NOT NULL;
