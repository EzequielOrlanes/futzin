package com.futzin.domain.session;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * Partida com cronômetro regressivo e os gols marcados, em ordem.
 *
 * @param goalLimit gols que um time precisa para a partida acabar; nulo se não houver limite
 * @param finishedAt nulo enquanto a partida não for encerrada
 * @param rotation nula se não houve troca com a reserva
 */
public record Match(
        Instant startedAt,
        Duration duration,
        Integer goalLimit,
        List<Goal> goals,
        Instant finishedAt,
        Rotation rotation) {

    public static final Duration MIN_DURATION = Duration.ofMinutes(1);
    public static final Duration MAX_DURATION = Duration.ofMinutes(90);
    public static final int MIN_GOAL_LIMIT = 1;
    public static final int MAX_GOAL_LIMIT = 20;

    public Match {
        Objects.requireNonNull(startedAt);
        Objects.requireNonNull(duration);
        goals = List.copyOf(goals);
        if (duration.compareTo(MIN_DURATION) < 0 || duration.compareTo(MAX_DURATION) > 0) {
            throw new IllegalArgumentException("A partida dura de " + MIN_DURATION.toMinutes() + " a "
                    + MAX_DURATION.toMinutes() + " minutos");
        }
        if (goalLimit != null && (goalLimit < MIN_GOAL_LIMIT || goalLimit > MAX_GOAL_LIMIT)) {
            throw new IllegalArgumentException(
                    "O limite vai de " + MIN_GOAL_LIMIT + " a " + MAX_GOAL_LIMIT + " gols");
        }
    }

    /** Partida recém-iniciada, sem limite de gols. */
    public Match(Instant startedAt, Duration duration) {
        this(startedAt, duration, null);
    }

    /** Partida recém-iniciada. */
    public Match(Instant startedAt, Duration duration, Integer goalLimit) {
        this(startedAt, duration, goalLimit, List.of(), null, null);
    }

    /** Se um dos times já fez os gols que encerram a partida. */
    public boolean isGoalLimitReached() {
        return goalLimit != null && (scoreOf(Team.RED) >= goalLimit || scoreOf(Team.BLUE) >= goalLimit);
    }

    public boolean isFinished() {
        return finishedAt != null;
    }

    public Instant endsAt() {
        return startedAt.plus(duration);
    }

    /** Tempo que falta no instante informado; zero depois de encerrada, nunca negativo. */
    public Duration remainingAt(Instant now) {
        Duration remaining = Duration.between(now, endsAt());
        return isFinished() || remaining.isNegative() ? Duration.ZERO : remaining;
    }

    /** Se foi encerrada ou o tempo acabou. */
    public boolean isOverAt(Instant now) {
        return remainingAt(now).isZero();
    }

    public int scoreOf(Team team) {
        return (int) goals.stream().filter(goal -> goal.team() == team).count();
    }

    public Optional<Goal> goal(int goalId) {
        return goals.stream().filter(goal -> goal.id() == goalId).findFirst();
    }

    Match withGoal(Goal goal) {
        List<Goal> updated = new ArrayList<>(goals);
        updated.add(goal);
        return withGoals(updated);
    }

    Match withoutGoal(int goalId) {
        return withGoals(goals.stream().filter(goal -> goal.id() != goalId).toList());
    }

    Match changingGoal(int goalId, UnaryOperator<Goal> change) {
        return withGoals(goals.stream()
                .map(goal -> goal.id() == goalId ? change.apply(goal) : goal)
                .toList());
    }

    Match finished(Instant when, Rotation applied) {
        return new Match(startedAt, duration, goalLimit, goals, Objects.requireNonNull(when), applied);
    }

    private Match withGoals(List<Goal> updated) {
        return new Match(startedAt, duration, goalLimit, updated, finishedAt, rotation);
    }
}
