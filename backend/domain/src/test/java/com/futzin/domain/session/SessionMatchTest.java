package com.futzin.domain.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SessionMatchTest {

    private static final Instant NOW = Instant.parse("2026-01-01T20:00:00Z");
    private static final Duration TEN_MINUTES = Duration.ofMinutes(10);

    @Test
    void hasNoMatchAtFirst() {
        assertThat(sessionWith(2).match()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 10})
    void startsWithAtLeastOnePlayerPerTeam(int players) {
        Session session = sessionWith(players);

        session.startMatch(TEN_MINUTES, NOW, bound -> 0);

        assertThat(session.match()).contains(new Match(NOW, TEN_MINUTES));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void doesNotStartWithAnEmptyTeam(int players) {
        Session session = sessionWith(players);

        assertThatThrownBy(() -> session.startMatch(TEN_MINUTES, NOW, bound -> 0))
                .isInstanceOf(MatchNotAllowedException.class)
                .hasMessageContaining("pelo menos 1 jogador");
        assertThat(session.match()).isEmpty();
    }

    @Test
    void doesNotRestartAMatchInProgress() {
        Session session = sessionWith(2);
        session.startMatch(TEN_MINUTES, NOW, bound -> 0);

        assertThatThrownBy(() -> session.startMatch(TEN_MINUTES, NOW.plusSeconds(60), bound -> 0))
                .isInstanceOf(MatchNotAllowedException.class);
        assertThat(session.match().orElseThrow().startedAt()).isEqualTo(NOW);
    }

    @Test
    void startsAnotherMatchAfterTheTimeIsUp() {
        Session session = sessionWith(2);
        session.startMatch(TEN_MINUTES, NOW, bound -> 0);
        Instant later = NOW.plus(TEN_MINUTES);

        session.startMatch(TEN_MINUTES, later, bound -> 0);

        assertThat(session.match().orElseThrow().startedAt()).isEqualTo(later);
    }

    @Test
    void copyKeepsTheMatch() {
        Session session = sessionWith(2);
        session.startMatch(TEN_MINUTES, NOW, bound -> 0);

        assertThat(session.copy().match()).isEqualTo(session.match());
    }

    private static Session sessionWith(int players) {
        Session session = Session.organizedBy(new SessionCode("FUT123"), new PlayerId("host"));
        IntStream.rangeClosed(1, players).forEach(n ->
                session.join(new PlayerId("player-" + n), new Nickname("Jogador " + n), bound -> 0));
        return session;
    }
}
