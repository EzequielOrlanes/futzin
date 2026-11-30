package com.futzin.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.futzin.application.port.out.Notification;
import com.futzin.application.port.out.PlayerNotifier.Delivery;
import com.futzin.application.port.out.PushSubscription;
import com.futzin.domain.session.Nickname;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PushMatchAnnouncerTest {

    private static final SessionCode CODE = new SessionCode("FUT123");
    private static final Instant NOW = Instant.parse("2026-01-01T20:00:00Z");

    private final FakePush push = new FakePush();
    private final PushMatchAnnouncer announcer = new PushMatchAnnouncer(push, push);
    private final Session session = Session.organizedBy(CODE, new PlayerId("host"), 1);

    @BeforeEach
    void startedMatch() {
        session.join(new PlayerId("ana"), new Nickname("Ana"), bound -> 0);
        session.join(new PlayerId("bia"), new Nickname("Bia"), bound -> 0);
        session.startMatch(Duration.ofMinutes(10), NOW, bound -> 0);
        push.save(CODE, new PlayerId("ana"), new PushSubscription("https://push/ana", "k", "a"));
        push.save(CODE, new PlayerId("bia"), new PushSubscription("https://push/bia", "k", "a"));
    }

    @Test
    void tellsEverySubscriberThatTheMatchStarted() {
        announcer.matchStarted(session);

        assertThat(push.sent).hasSize(2).containsOnly(
                new Notification("A partida começou! ⚽", "10 minutos no relógio", "/j/FUT123"));
    }

    @Test
    void announcesTheFinalScoreWhenTheTimeIsUp() {
        session.recordGoal(1, NOW);
        session.finishMatch(NOW, bound -> 0);

        announcer.matchEnded(session, true);

        assertThat(push.sent).hasSize(2).first()
                .isEqualTo(new Notification("Tempo esgotado! ⏱️", "Vermelho 1 x 0 Azul", "/j/FUT123"));
    }

    @Test
    void mentionsTheSwapWhenTheHostEndsEarly() {
        session.join(new PlayerId("caio"), new Nickname("Caio"), bound -> 0);
        session.finishMatch(NOW, bound -> 0);

        announcer.matchEnded(session, false);

        assertThat(push.sent).first().isEqualTo(new Notification(
                "Partida encerrada 🏁",
                "Vermelho 0 x 0 Azul. Times atualizados com a reserva",
                "/j/FUT123"));
    }

    @Test
    void forgetsExpiredSubscriptions() {
        push.delivery = Delivery.EXPIRED;

        announcer.matchStarted(session);

        assertThat(push.saved).isEmpty();
    }

    @Test
    void keepsSubscriptionsAfterAPassingFailure() {
        push.delivery = Delivery.FAILED;

        announcer.matchStarted(session);

        assertThat(push.saved).hasSize(2);
    }
}
