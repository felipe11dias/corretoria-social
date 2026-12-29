package com.corretoria.vo.shared;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.corretoria.enums.NotificationType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NotificationContentTest {

    @Test
    @DisplayName("NotificationContent - sem tipo - recusa")
    void shouldRequireType() {
        assertThatThrownBy(() -> NotificationContent.of(null, "Aviso"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("tipo");
    }

    @Test
    @DisplayName("NotificationContent - sem mensagem - recusa")
    void shouldRequireMessage() {
        assertThatThrownBy(() -> NotificationContent.of(NotificationType.NEW_FOLLOWER, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("mensagem");
    }
}
