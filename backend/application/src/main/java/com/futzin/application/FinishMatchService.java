package com.futzin.application;

import com.futzin.application.port.in.FinishMatch;
import com.futzin.application.port.out.SessionRepository;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.RandomSource;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.time.Clock;
import java.util.Objects;

public class FinishMatchService implements FinishMatch {

    private final SessionRepository sessions;
    private final Clock clock;
    private final RandomSource random;
    private final MatchAnnouncer announcer;

    public FinishMatchService(
            SessionRepository sessions, Clock clock, RandomSource random, MatchAnnouncer announcer) {
        this.sessions = Objects.requireNonNull(sessions);
        this.clock = Objects.requireNonNull(clock);
        this.random = Objects.requireNonNull(random);
        this.announcer = Objects.requireNonNull(announcer);
    }

    @Override
    public Session finish(SessionCode code, PlayerId requester) {
        Session finished = sessions.update(code, session -> {
                    if (!session.isHost(requester)) {
                        throw new NotHostException();
                    }
                    session.finishMatch(clock.instant(), random);
                    return session.copy();
                })
                .orElseThrow(() -> new SessionNotFoundException(code));
        Announcements.safely(() -> announcer.matchEnded(finished, false));
        return finished;
    }
}
