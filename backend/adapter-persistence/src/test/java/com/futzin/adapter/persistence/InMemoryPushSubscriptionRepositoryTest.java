package com.futzin.adapter.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.futzin.application.port.out.PushSubscription;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.SessionCode;
import org.junit.jupiter.api.Test;

class InMemoryPushSubscriptionRepositoryTest {

    private static final SessionCode FIRST = new SessionCode("AAAAAA");
    private static final SessionCode SECOND = new SessionCode("BBBBBB");
    private static final PlayerId ANA = new PlayerId("ana");

    private final InMemoryPushSubscriptionRepository repository = new InMemoryPushSubscriptionRepository();

    @Test
    void keepsSubscriptionsPerSession() {
        repository.save(FIRST, ANA, subscription("1"));

        assertThat(repository.findBySession(FIRST)).containsExactly(subscription("1"));
        assertThat(repository.findBySession(SECOND)).isEmpty();
    }

    @Test
    void replacesThePlayersPreviousSubscription() {
        repository.save(FIRST, ANA, subscription("1"));
        repository.save(FIRST, ANA, subscription("2"));

        assertThat(repository.findBySession(FIRST)).containsExactly(subscription("2"));
    }

    @Test
    void deletesFromEverySession() {
        repository.save(FIRST, ANA, subscription("1"));
        repository.save(SECOND, ANA, subscription("1"));
        repository.save(SECOND, new PlayerId("bia"), subscription("2"));

        repository.delete(subscription("1"));

        assertThat(repository.findBySession(FIRST)).isEmpty();
        assertThat(repository.findBySession(SECOND)).containsExactly(subscription("2"));
    }

    private static PushSubscription subscription(String id) {
        return new PushSubscription("https://push/" + id, "k", "a");
    }
}
