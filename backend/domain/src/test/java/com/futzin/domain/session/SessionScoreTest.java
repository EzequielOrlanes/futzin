package com.futzin.domain.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Com o sorteio fixo, os números ímpares ficam no Vermelho e os pares no Azul. */
class SessionScoreTest {

    private static final Instant NOW = Instant.parse("2026-01-01T20:00:00Z");
    private static final Duration TEN_MINUTES = Duration.ofMinutes(10);

    @Test
    void numbersParticipantsByArrival() {
        assertThat(sessionWith(3).participants()).extracting(Participant::number).containsExactly(1, 2, 3);
        assertThat(sessionWith(3).participantNumbered(2)).isPresent();
        assertThat(sessionWith(3).participantNumbered(9)).isEmpty();
    }

    @Test
    void goalsCountForTheScorersTeam() {
        Session session = started(4);

        session.recordGoal(1, NOW);
        session.recordGoal(1, NOW);
        session.recordGoal(2, NOW);

        Match match = session.match().orElseThrow();
        assertThat(match.scoreOf(Team.RED)).isEqualTo(2);
        assertThat(match.scoreOf(Team.BLUE)).isEqualTo(1);
        assertThat(match.goals()).extracting(Goal::id).containsExactly(1, 2, 3);
    }

    @Test
    void assistGoesToTheLatestTeamGoalWithoutOne() {
        Session session = started(6);
        session.recordGoal(1, NOW);
        session.recordGoal(1, NOW);
        session.recordGoal(2, NOW);

        session.recordAssist(3, NOW);

        assertThat(goals(session)).extracting(Goal::assistantNumber).containsExactly(null, 3, null);
        session.recordAssist(5, NOW);
        assertThat(goals(session)).extracting(Goal::assistantNumber).containsExactly(5, 3, null);
    }

    @Test
    void assistNeedsATeammatesGoal() {
        Session session = started(4);
        session.recordGoal(1, NOW);

        assertThatThrownBy(() -> session.recordAssist(1, NOW)).isInstanceOf(MatchNotAllowedException.class);
        assertThatThrownBy(() -> session.recordAssist(2, NOW)).isInstanceOf(MatchNotAllowedException.class);
    }

    @Test
    void removingAGoalRemovesItsAssist() {
        Session session = started(4);
        session.recordGoal(1, NOW);
        session.recordAssist(3, NOW);

        session.removeGoal(1, NOW);

        assertThat(goals(session)).isEmpty();
    }

    @Test
    void removingAnAssistKeepsTheGoal() {
        Session session = started(4);
        session.recordGoal(1, NOW);
        session.recordAssist(3, NOW);

        session.removeAssist(1, NOW);

        assertThat(goals(session)).containsExactly(new Goal(1, Team.RED, 1, null));
    }

    @Test
    void neverReusesGoalIds() {
        Session session = started(2);
        session.recordGoal(1, NOW);
        session.removeGoal(1, NOW);
        session.recordGoal(1, NOW);
        session.startMatch(TEN_MINUTES, NOW.plus(TEN_MINUTES), bound -> 0);

        assertThat(goals(session)).isEmpty();
        session.recordGoal(1, NOW.plus(TEN_MINUTES));
        assertThat(goals(session)).extracting(Goal::id).containsExactly(3);
    }

    @Test
    void rejectsUnknownGoals() {
        Session session = started(2);

        assertThatThrownBy(() -> session.removeGoal(7, NOW)).isInstanceOf(MatchNotAllowedException.class);
        assertThatThrownBy(() -> session.removeAssist(7, NOW)).isInstanceOf(MatchNotAllowedException.class);
    }

    @Test
    void needsAMatchToScore() {
        Session session = sessionWith(2);

        assertThatThrownBy(() -> session.recordGoal(1, NOW))
                .isInstanceOf(MatchNotAllowedException.class)
                .hasMessageContaining("não começou");
    }

    @Test
    void reservesCannotScore() {
        Session session = started(11);

        assertThatThrownBy(() -> session.recordGoal(11, NOW)).isInstanceOf(MatchNotAllowedException.class);
        assertThatThrownBy(() -> session.recordAssist(11, NOW)).isInstanceOf(MatchNotAllowedException.class);
    }

    @Test
    void rejectsUnknownPlayers() {
        Session session = started(2);

        assertThatIllegalArgumentException().isThrownBy(() -> session.recordGoal(99, NOW));
    }

    @Test
    void goalCannotBeAssistedByItsScorer() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Goal(1, Team.RED, 4, 4));
    }

    @Test
    void copyKeepsGoalsAndStaysIndependent() {
        Session session = started(2);
        session.recordGoal(1, NOW);

        Session copy = session.copy();
        copy.recordGoal(2, NOW);

        assertThat(goals(session)).hasSize(1);
        assertThat(goals(copy)).extracting(Goal::id).containsExactly(1, 2);
    }

    @Test
    void reachingTheGoalLimitWaitsForTheHostAndBlocksNewGoals() {
        Session session = limitedTo(2);
        session.recordGoal(1, NOW);
        assertThat(session.match().orElseThrow().isGoalLimitReached()).isFalse();

        session.recordGoal(1, NOW);

        assertThat(session.match().orElseThrow().isGoalLimitReached()).isTrue();
        assertThat(session.match().orElseThrow().isFinished()).isFalse();
        assertThatThrownBy(() -> session.recordGoal(2, NOW))
                .isInstanceOf(MatchNotAllowedException.class)
                .hasMessageContaining("limite de gols");
    }

    @Test
    void theDecidingGoalCanBeAssistedOrUndone() {
        Session session = limitedTo(1);
        session.recordGoal(1, NOW);

        session.recordAssist(3, NOW);
        session.removeGoal(1, NOW);

        assertThat(session.match().orElseThrow().isGoalLimitReached()).isFalse();
        session.recordGoal(2, NOW);
        assertThat(session.match().orElseThrow().isGoalLimitReached()).isTrue();
    }

    @Test
    void withoutAGoalLimitTheMatchNeverReachesIt() {
        Session session = started(2);
        IntStream.range(0, 30).forEach(n -> session.recordGoal(1, NOW));

        assertThat(session.match().orElseThrow().isGoalLimitReached()).isFalse();
    }

    private static Session limitedTo(int goalLimit) {
        Session session = sessionWith(4);
        session.startMatch(TEN_MINUTES, goalLimit, NOW, bound -> 0);
        return session;
    }

    private static java.util.List<Goal> goals(Session session) {
        return session.match().orElseThrow().goals();
    }

    private static Session started(int players) {
        Session session = sessionWith(players);
        session.startMatch(TEN_MINUTES, NOW, bound -> 0);
        return session;
    }

    private static Session sessionWith(int players) {
        Session session = Session.organizedBy(new SessionCode("FUT123"), new PlayerId("host"));
        IntStream.rangeClosed(1, players).forEach(n ->
                session.join(new PlayerId("player-" + n), new Nickname("Jogador " + n), bound -> 0));
        return session;
    }
}
