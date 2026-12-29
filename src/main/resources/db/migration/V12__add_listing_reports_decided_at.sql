-- Data da decisao da denuncia, em coluna propria.
--
-- last_updated_at servia de aproximacao, mas e auditoria: muda com qualquer escrita na linha.
-- Quem denunciou passa a acompanhar o desfecho, e a data que ele ve precisa ser a da decisao.

ALTER TABLE listing_reports ADD COLUMN decided_at TIMESTAMP;

-- As denuncias ja decididas so foram escritas duas vezes, na abertura e na decisao, entao a
-- ultima escrita e a data da decisao.
UPDATE listing_reports SET decided_at = last_updated_at WHERE status <> 'OPEN';

ALTER TABLE listing_reports
    ADD CONSTRAINT ck_listing_reports_decided_at CHECK ((status = 'OPEN') = (decided_at IS NULL));

-- "Minhas denuncias".
CREATE INDEX idx_listing_reports_reporter_id ON listing_reports (reporter_id);
