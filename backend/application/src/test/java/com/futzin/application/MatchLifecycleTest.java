package com.futzin.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.futzin.domain.session.Match;
import com.futzin.domain.session.Nickname;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.RandomSource;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Início, fim pelo tempo, fim pelo anfitrião e mudança do tamanho dos times. */
class MatchLifecycleTest {

    private static final SessionCode CODE = new SessionCode("FUT123");
    private static final PlayerId HOST = new PlayerId("host");
    private static final PlayerId ANA = new PlayerId("a");
    private static final Instant NOW = Instant.parse("2026-01-01T20:00:00Z");
    private static final Duration TEN_MINUTES = Duration.ofMinutes(10);
    private static final RandomSource RANDOM = bound -> 0;

    private final FakeSessionRepository sessions = new FakeSessionRepository();
    private final MutableClock clock = new MutableClock();
    private final List<Runnable> tasks = new ArrayList<>();
    private final List<Instant> times = new ArrayList<>();
    private final List<String> announced = new ArrayList<>();
    private final MatchAnnouncer announcer = new MatchAnnouncer() {
        @Override
        public void matchStarted(Session session) {
            announced.add("início");
        }

        @Override
        public void matchEnded(Session session, boolean timeIsUp) {
            announced.add(timeIsUp ? "tempo" : "encerrada");
        }
    };
    private final MatchTimer timer = new MatchTimer(
            sessions,
            (when, task) -> {
                times.add(when);
                tasks.add(task);
            },
            clock,
            RANDOM,
            announcer);
    private final StartMatchService start = new StartMatchService(sessions, clock, RANDOM, timer, announcer);
    private final FinishMatchService finish = new FinishMatchService(sessions, clock, RANDOM, announcer);
    private final ChangeTeamSizeService teamSize = new ChangeTeamSizeService(sessions, clock, RANDOM);

    @BeforeEach
    void sessionWithTwoPlayers() {
        Session session = Session.organizedBy(CODE, HOST);
        session.join(ANA, new Nickname("Ana"), RANDOM);
        session.join(new PlayerId("b"), new Nickname("Bia"), RANDOM);
        sessions.add(session);
    }

    @Test
    void hostStartsTheMatchAtTheCurrentTime() {
        Session result = start.start(CODE, HOST, TEN_MINUTES, null);

        assertThat(result.match()).contains(new Match(NOW, TEN_MINUTES));
        assertThat(match().isFinished()).isFalse();
        assertThat(times).containsExactly(NOW.plus(TEN_MINUTES));
        assertThat(announced).containsExactly("início");
    }

    @Test
    void hostStartsTheMatchWithAGoalLimit() {
        start.start(CODE, HOST, TEN_MINUTES, 3);

        assertThat(match().goalLimit()).isEqualTo(3);
    }

    @Test
    void finishesTheMatchWhenTheTimeIsUp() {
        start.start(CODE, HOST, TEN_MINUTES, null);
        clock.now = NOW.plus(TEN_MINUTES);

        tasks.get(0).run();

        assertThat(match().isFinished()).isTrue();
        assertThat(announced).containsExactly("início", "tempo");
        assertThat(tasks).hasSize(1);
    }

    @Test
    void triesAgainWhenTheSchedulerFiresEarly() {
        start.start(CODE, HOST, TEN_MINUTES, null);
        clock.now = NOW.plus(TEN_MINUTES).minusMillis(1);

        tasks.get(0).run();

        assertThat(match().isFinished()).isFalse();
        assertThat(tasks).hasSize(2);
        clock.now = times.get(1);
        tasks.get(1).run();
        assertThat(match().isFinished()).isTrue();
    }

    @Test
    void hostEndsTheMatchEarlyAndTheTimerStaysQuiet() {
        start.start(CODE, HOST, TEN_MINUTES, null);

        assertThat(finish.finish(CODE, HOST).match().orElseThrow().isFinished()).isTrue();
        clock.now = NOW.plus(TEN_MINUTES);
        tasks.get(0).run();

        assertThat(announced).containsExactly("início", "encerrada");
        assertThat(tasks).hasSize(1);
    }

    @Test
    void theTimerOfAnOldMatchIgnoresTheNewOne() {
        start.start(CODE, HOST, TEN_MINUTES, null);
        finish.finish(CODE, HOST);
        clock.now = NOW.plusSeconds(1);
        start.start(CODE, HOST, TEN_MINUTES, null);
        clock.now = NOW.plus(TEN_MINUTES);

        tasks.get(0).run();

        assertThat(match().isFinished()).isFalse();
    }

    @Test
    void aFailedAnnouncementDoesNotStopTheMatch() {
        StartMatchService failing = new StartMatchService(sessions, clock, RANDOM, timer, new MatchAnnouncer() {
            @Override
            public void matchStarted(Session session) {
                throw new IllegalStateException("sem rede");
            }

            @Override
            public void matchEnded(Session session, boolean timeIsUp) {
            }
        });

        failing.start(CODE, HOST, TEN_MINUTES, null);

        assertThat(match().isFinished()).isFalse();
    }

    @Test
    void hostChangesTheTeamSize() {
        assertThat(teamSize.change(CODE, HOST, 7).teamSize()).isEqualTo(7);
        assertThat(sessions.findByCode(CODE).orElseThrow().teamSize()).isEqualTo(7);
    }

    @Test
    void otherPlayersCannotControlTheMatch() {
        assertThatThrownBy(() -> start.start(CODE, ANA, TEN_MINUTES, null)).isInstanceOf(NotHostException.class);
        start.start(CODE, HOST, TEN_MINUTES, null);
        assertThatThrownBy(() -> finish.finish(CODE, ANA)).isInstanceOf(NotHostException.class);
        assertThatThrownBy(() -> teamSize.change(CODE, ANA, 3)).isInstanceOf(NotHostException.class);
        assertThat(match().isFinished()).isFalse();
    }

    @Test
    void failsWhenTheSessionDoesNotExist() {
        SessionCode unknown = new SessionCode("ZZZZZZ");

        assertThatThrownBy(() -> start.start(unknown, HOST, TEN_MINUTES, null))
                .isInstanceOf(SessionNotFoundException.class);
        assertThatThrownBy(() -> finish.finish(unknown, HOST)).isInstanceOf(SessionNotFoundException.class);
        assertThatThrownBy(() -> teamSize.change(unknown, HOST, 3)).isInstanceOf(SessionNotFoundException.class);
    }

    private Match match() {
        return sessions.findByCode(CODE).orElseThrow().match().orElseThrow();
    }

    private static final class MutableClock extends Clock {

        private Instant now = NOW;

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
