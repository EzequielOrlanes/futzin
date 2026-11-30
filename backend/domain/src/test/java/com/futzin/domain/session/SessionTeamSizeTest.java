package com.futzin.domain.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SessionTeamSizeTest {

    private static final Instant NOW = Instant.parse("2026-01-01T20:00:00Z");
    private static final RandomSource FIRST = bound -> 0;
    private static final SessionCode CODE = new SessionCode("FUT123");
    private static final PlayerId HOST = new PlayerId("host");

    @Test
    void defaultsToFivePerSide() {
        assertThat(Session.organizedBy(CODE, HOST).teamSize()).isEqualTo(5);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 7, 11})
    void fillsTheChosenSizeBeforeUsingTheBench(int size) {
        Session session = sessionWith(size, size * 2 + 1);

        assertThat(session.playersOf(Team.RED)).hasSize(size);
        assertThat(session.playersOf(Team.BLUE)).hasSize(size);
        assertThat(session.queue()).hasSize(1);
    }

    @Test
    void playingHostRespectsTheChosenSize() {
        Session session = Session.playedBy(CODE, HOST, new Nickname("Dono"), 3, FIRST);

        assertThat(session.teamSize()).isEqualTo(3);
        assertThat(session.participant(HOST)).isPresent();
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 12})
    void rejectsSizesOutsideTheLimits(int size) {
        assertThatIllegalArgumentException().isThrownBy(() -> Session.organizedBy(CODE, HOST, size));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Session.organizedBy(CODE, HOST).changeTeamSize(size, NOW, FIRST));
    }

    @Test
    void growingBringsReservesToTheField() {
        Session session = sessionWith(2, 8);

        session.changeTeamSize(3, NOW, FIRST);

        assertThat(session.playersOf(Team.RED)).hasSize(3);
        assertThat(session.playersOf(Team.BLUE)).hasSize(3);
        assertThat(numbers(session.queue())).containsExactly(7, 8);
    }

    @Test
    void shrinkingSendsTheLatestArrivalsToTheFrontOfTheBench() {
        Session session = sessionWith(3, 8);

        session.changeTeamSize(2, NOW, FIRST);

        assertThat(numbers(session.playersOf(Team.RED))).containsExactly(1, 3);
        assertThat(numbers(session.playersOf(Team.BLUE))).containsExactly(2, 4);
        assertThat(numbers(session.queue())).containsExactly(5, 6, 7, 8);
    }

    @Test
    void cannotChangeDuringAMatch() {
        Session session = sessionWith(5, 2);
        session.startMatch(Duration.ofMinutes(10), NOW, FIRST);

        assertThatThrownBy(() -> session.changeTeamSize(3, NOW, FIRST))
                .isInstanceOf(MatchNotAllowedException.class);
        assertThat(session.teamSize()).isEqualTo(5);
    }

    @Test
    void canChangeAfterTheMatchEndsAndCopyKeepsEverything() {
        Session session = sessionWith(5, 12);
        session.startMatch(Duration.ofMinutes(10), NOW, FIRST);

        session.changeTeamSize(4, NOW.plusSeconds(600), FIRST);
        Session copy = session.copy();

        assertThat(copy.teamSize()).isEqualTo(4);
        assertThat(copy.queue()).isEqualTo(session.queue());
    }

    private static Session sessionWith(int size, int players) {
        Session session = Session.organizedBy(CODE, HOST, size);
        IntStream.rangeClosed(1, players).forEach(n ->
                session.join(new PlayerId("player-" + n), new Nickname("Jogador " + n), FIRST));
        return session;
    }

    private static List<Integer> numbers(List<Participant> participants) {
        return participants.stream().map(Participant::number).toList();
    }
}
