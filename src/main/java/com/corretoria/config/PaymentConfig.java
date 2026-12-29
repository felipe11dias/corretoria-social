package com.corretoria.config;

import com.corretoria.service.PaymentProperties;
import com.corretoria.service.SubscriptionProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Habilita as propriedades de recebimento e do plano. */
@Configuration
@EnableConfigurationProperties({PaymentProperties.class, SubscriptionProperties.class})
public class PaymentConfig {
}
