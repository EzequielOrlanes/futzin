package com.futzin.bootstrap;

import com.futzin.adapter.persistence.InMemoryPushSubscriptionRepository;
import com.futzin.adapter.persistence.InMemorySessionRepository;
import com.futzin.adapter.web.HeaderPlayerIdentity;
import com.futzin.adapter.web.PlayerIdentity;
import com.futzin.application.port.out.PushSubscriptionRepository;
import com.futzin.application.port.out.SessionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Adapters provisórios, ativos somente no perfil {@code local}. Sem esse perfil a aplicação não
 * inicia, o que impede publicá-los por engano.
 */
@Configuration
@Profile("local")
class LocalAdaptersConfiguration {

    @Bean
    SessionRepository sessionRepository() {
        return new InMemorySessionRepository();
    }

    @Bean
    PushSubscriptionRepository pushSubscriptionRepository() {
        return new InMemoryPushSubscriptionRepository();
    }

    @Bean
    PlayerIdentity playerIdentity() {
        return new HeaderPlayerIdentity();
    }
}
