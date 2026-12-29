-- Tres avisos novos: a decisao da denuncia, para quem denunciou, e a confirmacao de pagamento
-- da doacao e da assinatura.

ALTER TABLE notifications DROP CONSTRAINT ck_notifications_type;

ALTER TABLE notifications
    ADD CONSTRAINT ck_notifications_type CHECK (type IN (
        'SEARCH_MATCH', 'NEW_PROPOSAL', 'PROPOSAL_STATUS_CHANGED', 'NEW_PROPOSAL_MESSAGE',
        'NEW_REVIEW', 'NEW_FOLLOWER', 'LISTING_REPORTED', 'LISTING_REPORT_DECIDED',
        'DONATION_CONFIRMED', 'SUBSCRIPTION_ACTIVATED'));
