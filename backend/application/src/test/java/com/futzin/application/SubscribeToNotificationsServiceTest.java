package com.futzin.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.futzin.application.port.out.PushSubscription;
import com.futzin.domain.session.Nickname;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SubscribeToNotificationsServiceTest {

    private static final SessionCode CODE = new SessionCode("FUT123");
    private static final PushSubscription SUBSCRIPTION = new PushSubscription("https://push/1", "k", "a");

    private final FakeSessionRepository sessions = new FakeSessionRepository();
    private final FakePush push = new FakePush();
    private final SubscribeToNotificationsService service =
            new SubscribeToNotificationsService(sessions, push, push);

    @BeforeEach
    void session() {
        Session session = Session.organizedBy(CODE, new PlayerId("host"));
        session.join(new PlayerId("ana"), new Nickname("Ana"), bound -> 0);
        sessions.add(session);
    }

    @ParameterizedTest
    @ValueSource(strings = {"host", "ana"})
    void savesTheSubscriptionOfHostAndParticipants(String player) {
        service.subscribe(CODE, new PlayerId(player), SUBSCRIPTION);

        assertThat(push.findBySession(CODE)).containsExactly(SUBSCRIPTION);
    }

    @Test
    void refusesOutsiders() {
        assertThatThrownBy(() -> service.subscribe(CODE, new PlayerId("estranho"), SUBSCRIPTION))
                .isInstanceOf(NotAllowedException.class);
        assertThat(push.saved).isEmpty();
    }

    @Test
    void refusesUnsupportedAddresses() {
        push.supported = false;

        assertThatIllegalArgumentException()
                .isThrownBy(() -> service.subscribe(CODE, new PlayerId("ana"), SUBSCRIPTION));
        assertThat(push.saved).isEmpty();
    }

    @Test
    void failsWhenTheSessionDoesNotExist() {
        assertThatThrownBy(() ->
                        service.subscribe(new SessionCode("ZZZZZZ"), new PlayerId("ana"), SUBSCRIPTION))
                .isInstanceOf(SessionNotFoundException.class);
    }

    @Test
    void exposesThePublicKey() {
        assertThat(service.publicKey()).contains("chave");
    }

    @Test
    void requiresACompleteSubscription() {
        assertThatIllegalArgumentException().isThrownBy(() -> new PushSubscription("https://push/1", " ", "a"));
    }
}
