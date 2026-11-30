package com.futzin.domain.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Com o sorteio sempre em zero, os números ímpares até 10 ficam no Vermelho e os pares no Azul; no
 * empate o Vermelho é o perdedor.
 */
class SessionRotationTest {

    private static final Instant NOW = Instant.parse("2026-01-01T20:00:00Z");
    private static final Duration TEN_MINUTES = Duration.ofMinutes(10);
    private static final RandomSource FIRST = bound -> 0;

    @Test
    void withoutReservesNobodyMoves() {
        Session session = started(10);

        session.finishMatch(NOW, FIRST);

        Match match = session.match().orElseThrow();
        assertThat(match.isFinished()).isTrue();
        assertThat(match.rotation()).isNull();
        assertThat(numbers(session.playersOf(Team.RED))).containsExactly(1, 3, 5, 7, 9);
    }

    @Test
    void fullBenchReplacesTheWholeLosingTeam() {
        Session session = started(15);
        session.recordGoal(1, NOW);

        session.finishMatch(NOW, FIRST);

        assertThat(numbers(session.playersOf(Team.BLUE))).containsExactly(11, 12, 13, 14, 15);
        assertThat(numbers(session.playersOf(Team.RED))).containsExactly(1, 3, 5, 7, 9);
        assertThat(numbers(session.queue())).containsExactly(2, 4, 6, 8, 10);
        assertThat(session.match().orElseThrow().rotation()).isEqualTo(
                new Rotation(Team.BLUE, false, List.of(11, 12, 13, 14, 15), List.of(2, 4, 6, 8, 10)));
    }

    @Test
    void onlyTheFirstReservesEnterAndTheRestKeepTheirPlaces() {
        Session session = started(18);
        session.recordGoal(2, NOW);

        session.finishMatch(NOW, FIRST);

        assertThat(numbers(session.playersOf(Team.RED))).containsExactly(11, 12, 13, 14, 15);
        assertThat(numbers(session.queue())).containsExactly(16, 17, 18, 1, 3, 5, 7, 9);
    }

    @Test
    void fewReservesEnterAndSomeLosersAreDrawnToStay() {
        Session session = started(12);
        session.recordGoal(1, NOW);

        session.finishMatch(NOW, FIRST);

        // Entram 11 e 12; com o sorteio em zero, saem os dois primeiros do Azul.
        assertThat(numbers(session.playersOf(Team.BLUE))).containsExactly(6, 8, 10, 11, 12);
        assertThat(numbers(session.queue())).containsExactly(2, 4);
        assertThat(numbers(session.playersOf(Team.RED))).hasSize(5);
    }

    @ParameterizedTest
    @CsvSource({"0, RED", "1, BLUE"})
    void drawPicksTheLoserAtRandom(int drawnTeam, Team loser) {
        Session session = started(15);

        session.finishMatch(NOW, bound -> bound == 2 ? drawnTeam : 0);

        Rotation rotation = session.match().orElseThrow().rotation();
        assertThat(rotation.drawn()).isTrue();
        assertThat(rotation.loser()).isEqualTo(loser);
        assertThat(numbers(session.playersOf(loser))).containsExactly(11, 12, 13, 14, 15);
    }

    @ParameterizedTest
    @CsvSource({"15", "19"})
    void onADrawWithoutTwoFullTeamsWaitingOnlyOneTeamLeaves(int players) {
        Session session = started(players);

        session.finishMatch(NOW, FIRST);

        assertThat(numbers(session.playersOf(Team.RED))).containsExactly(11, 12, 13, 14, 15);
        assertThat(numbers(session.playersOf(Team.BLUE))).containsExactly(2, 4, 6, 8, 10);
        assertThat(numbers(session.queue())).endsWith(1, 3, 5, 7, 9).hasSize(players - 10);
    }

    @Test
    void onADrawWithExactlyTwoFullTeamsWaitingBothTeamsLeave() {
        Session session = started(20);

        session.finishMatch(NOW, FIRST);

        assertThat(numbers(session.playersOf(Team.RED))).containsExactly(11, 12, 13, 14, 15);
        assertThat(numbers(session.playersOf(Team.BLUE))).containsExactly(16, 17, 18, 19, 20);
        assertThat(numbers(session.queue())).containsExactly(1, 3, 5, 7, 9, 2, 4, 6, 8, 10);
    }

    @Test
    void onADrawAHugeBenchReplacesBothTeams() {
        Session session = started(22);

        session.finishMatch(NOW, FIRST);

        assertThat(numbers(session.playersOf(Team.RED))).containsExactly(11, 12, 13, 14, 15);
        assertThat(numbers(session.playersOf(Team.BLUE))).containsExactly(16, 17, 18, 19, 20);
        assertThat(numbers(session.queue())).containsExactly(21, 22, 1, 3, 5, 7, 9, 2, 4, 6, 8, 10);
    }

    @Test
    void neverLosesPlayersNorExceedsTheTeamSize() {
        for (int seed = 0; seed < 200; seed++) {
            Random random = new Random(seed);
            int size = 1 + random.nextInt(11);
            int players = 2 + random.nextInt(30);
            Session session = Session.organizedBy(code(), host(), size);
            join(session, players, random::nextInt);

            for (int round = 0; round < 5; round++) {
                session.startMatch(TEN_MINUTES, NOW, random::nextInt);
                if (random.nextBoolean()) {
                    session.recordGoal(session.playersOf(Team.RED).get(0).number(), NOW);
                }
                session.finishMatch(NOW, random::nextInt);

                assertThat(session.playersOf(Team.RED)).hasSizeLessThanOrEqualTo(size);
                assertThat(session.playersOf(Team.BLUE)).hasSizeLessThanOrEqualTo(size);
                assertThat(session.queue()).doesNotHaveDuplicates().allMatch(Participant::isReserve);
                assertThat(session.playersOf(Team.RED).size()
                                + session.playersOf(Team.BLUE).size()
                                + session.queue().size())
                        .isEqualTo(players);
            }
        }
    }

    @Test
    void finishesByItselfOnlyWhenTheTimeIsUp() {
        Session session = started(12);

        assertThat(session.finishMatchIfTimeIsUp(NOW.plusSeconds(599), FIRST)).isFalse();
        assertThat(session.finishMatchIfTimeIsUp(NOW.plus(TEN_MINUTES), FIRST)).isTrue();
        assertThat(session.finishMatchIfTimeIsUp(NOW.plus(TEN_MINUTES), FIRST)).isFalse();
        assertThat(session.match().orElseThrow().finishedAt()).isEqualTo(NOW.plus(TEN_MINUTES));
    }

    @Test
    void startingAfterTheTimeIsUpAppliesThePendingRotation() {
        Session session = started(15);
        session.recordGoal(1, NOW);

        session.startMatch(TEN_MINUTES, NOW.plus(TEN_MINUTES), FIRST);

        assertThat(numbers(session.playersOf(Team.BLUE))).containsExactly(11, 12, 13, 14, 15);
        assertThat(session.match().orElseThrow().isFinished()).isFalse();
    }

    @Test
    void cannotFinishTwiceNorBeforeStarting() {
        Session session = started(2);
        session.finishMatch(NOW, FIRST);

        assertThatThrownBy(() -> session.finishMatch(NOW, FIRST)).isInstanceOf(MatchNotAllowedException.class);
        assertThatThrownBy(() -> Session.organizedBy(code(), host()).finishMatch(NOW, FIRST))
                .isInstanceOf(MatchNotAllowedException.class);
    }

    @Test
    void theScoreIsLockedAfterTheEnd() {
        Session session = started(2);
        session.recordGoal(1, NOW);

        assertThatThrownBy(() -> session.recordGoal(1, NOW.plus(TEN_MINUTES)))
                .isInstanceOf(MatchNotAllowedException.class);
        session.finishMatch(NOW, FIRST);
        assertThatThrownBy(() -> session.removeGoal(1, NOW)).isInstanceOf(MatchNotAllowedException.class);
    }

    private static Session started(int players) {
        Session session = Session.organizedBy(code(), host());
        join(session, players, FIRST);
        session.startMatch(TEN_MINUTES, NOW, FIRST);
        return session;
    }

    private static void join(Session session, int players, RandomSource random) {
        IntStream.rangeClosed(1, players).forEach(n ->
                session.join(new PlayerId("player-" + n), new Nickname("Jogador " + n), random));
    }

    private static List<Integer> numbers(List<Participant> participants) {
        return participants.stream().map(Participant::number).toList();
    }

    private static SessionCode code() {
        return new SessionCode("FUT123");
    }

    private static PlayerId host() {
        return new PlayerId("host");
    }
}
