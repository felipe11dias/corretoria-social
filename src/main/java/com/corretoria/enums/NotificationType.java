package com.corretoria.enums;

/**
 * Motivo de uma notificação.
 *
 * <p>O banco repete esta lista no {@code CHECK} {@code ck_notifications_type}: um tipo novo
 * aqui exige uma migration que o acrescente lá.
 */
public enum NotificationType {

    SEARCH_MATCH,
    NEW_PROPOSAL,
    PROPOSAL_STATUS_CHANGED,
    NEW_PROPOSAL_MESSAGE,
    NEW_REVIEW,
    NEW_FOLLOWER,
    LISTING_REPORTED,
    LISTING_REPORT_DECIDED,
    DONATION_CONFIRMED,
    SUBSCRIPTION_ACTIVATED
}
