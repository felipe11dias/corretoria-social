package com.corretoria.mapper;

import com.corretoria.entity.Notification;
import com.corretoria.vo.shared.NotificationContent;
import com.corretoria.vo.v1.response.NotificationResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * Tradução do agregado {@link Notification}.
 *
 * <p>Não há entrada a partir de um {@code Request}: notificação não é criada por requisição de
 * ninguém — nasce de um fato do sistema (anúncio compatível publicado, proposta recebida), cujo
 * conteúdo o serviço de origem descreve. O destinatário fica de fora do mapeamento e é
 * atribuído pelo serviço.
 */
@Mapper
public interface NotificationMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "recipient", ignore = true)
    @Mapping(target = "read", ignore = true)
    Notification toEntity(NotificationContent content);

    NotificationResponse toResponse(Notification notification);
}
