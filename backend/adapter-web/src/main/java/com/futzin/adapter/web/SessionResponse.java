package com.futzin.adapter.web;

import com.futzin.domain.session.Match;
import com.futzin.domain.session.Participant;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Rotation;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.Team;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * A sessão vista por um jogador. Os identificadores dos jogadores não são expostos, para que um não
 * possa se passar por outro; nos lances, eles são citados pelo número.
 */
public record SessionResponse(
        String code,
        boolean youAreHost,
        int teamSize,
        List<ParticipantResponse> red,
        List<ParticipantResponse> blue,
        List<ParticipantResponse> queue,
        MatchResponse match) {

    public record ParticipantResponse(int number, String nickname, boolean you, boolean host) {
    }

    /** O tempo restante é calculado no servidor, para não depender do relógio de cada celular. */
    public record MatchResponse(
            String startedAt,
            long durationSeconds,
            long remainingMillis,
            Integer goalLimit,
            boolean goalLimitReached,
            int redScore,
            int blueScore,
            List<GoalResponse> goals,
            boolean finished,
            RotationResponse rotation) {
    }

    public record RotationResponse(String loser, boolean drawn, List<Integer> entered, List<Integer> left) {
    }

    public record GoalResponse(int id, String team, int scorer, Integer assistant) {
    }

    static SessionResponse from(Session session, PlayerId viewer, Instant now) {
        return new SessionResponse(
                session.code().value(),
                session.isHost(viewer),
                session.teamSize(),
                participants(session, session.playersOf(Team.RED), viewer),
                participants(session, session.playersOf(Team.BLUE), viewer),
                participants(session, session.queue(), viewer),
                session.match().map(match -> match(match, now)).orElse(null));
    }

    private static MatchResponse match(Match match, Instant now) {
        return new MatchResponse(
                match.startedAt().toString(),
                match.duration().toSeconds(),
                match.remainingAt(now).toMillis(),
                match.goalLimit(),
                match.isGoalLimitReached(),
                match.scoreOf(Team.RED),
                match.scoreOf(Team.BLUE),
                match.goals().stream()
                        .map(goal -> new GoalResponse(
                                goal.id(),
                                name(goal.team()),
                                goal.scorer(),
                                goal.assistantNumber()))
                        .toList(),
                match.isFinished(),
                rotation(match.rotation()));
    }

    private static RotationResponse rotation(Rotation rotation) {
        return rotation == null
                ? null
                : new RotationResponse(
                        name(rotation.loser()), rotation.drawn(), rotation.entered(), rotation.left());
    }

    private static String name(Team team) {
        return team.name().toLowerCase(Locale.ROOT);
    }

    private static List<ParticipantResponse> participants(
            Session session, List<Participant> participants, PlayerId viewer) {
        return participants.stream()
                .map(participant -> new ParticipantResponse(
                        participant.number(),
                        participant.nickname().value(),
                        participant.id().equals(viewer),
                        session.isHost(participant.id())))
                .toList();
    }
}
