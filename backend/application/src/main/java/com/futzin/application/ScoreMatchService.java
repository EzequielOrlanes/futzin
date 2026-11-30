package com.futzin.application;

import com.futzin.application.port.in.ScoreMatch;
import com.futzin.application.port.out.SessionRepository;
import com.futzin.domain.session.Goal;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

public class ScoreMatchService implements ScoreMatch {

    private final SessionRepository sessions;

    private final Clock clock;

    public ScoreMatchService(SessionRepository sessions, Clock clock) {
        this.clock = Objects.requireNonNull(clock);
        this.sessions = Objects.requireNonNull(sessions);
    }

    @Override
    public Session addGoal(SessionCode code, PlayerId requester, int playerNumber) {
        return change(code, session -> {
            authorize(session, requester, Optional.of(playerNumber));
            session.recordGoal(playerNumber, clock.instant());
        });
    }

    @Override
    public Session addAssist(SessionCode code, PlayerId requester, int playerNumber) {
        return change(code, session -> {
            authorize(session, requester, Optional.of(playerNumber));
            session.recordAssist(playerNumber, clock.instant());
        });
    }

    @Override
    public Session removeGoal(SessionCode code, PlayerId requester, int goalId) {
        return change(code, session -> {
            authorize(session, requester, goal(session, goalId).map(Goal::scorer));
            session.removeGoal(goalId, clock.instant());
        });
    }

    @Override
    public Session removeAssist(SessionCode code, PlayerId requester, int goalId) {
        return change(code, session -> {
            authorize(session, requester, goal(session, goalId).flatMap(Goal::assistant));
            session.removeAssist(goalId, clock.instant());
        });
    }

    private static Optional<Goal> goal(Session session, int goalId) {
        return session.match().flatMap(match -> match.goal(goalId));
    }

    /** Permite o anfitrião ou o próprio dono do lance. */
    private static void authorize(Session session, PlayerId requester, Optional<Integer> ownerNumber) {
        boolean owner = ownerNumber
                .flatMap(session::participantNumbered)
                .filter(participant -> participant.id().equals(requester))
                .isPresent();
        if (!owner && !session.isHost(requester)) {
            throw new NotAllowedException("Você só pode alterar os seus próprios gols e assistências");
        }
    }

    private Session change(SessionCode code, Consumer<Session> action) {
        return sessions.update(code, session -> {
                    action.accept(session);
                    return session.copy();
                })
                .orElseThrow(() -> new SessionNotFoundException(code));
    }
}
