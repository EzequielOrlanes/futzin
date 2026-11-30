package com.futzin.application;

import com.futzin.application.port.in.StartMatch;
import com.futzin.application.port.out.SessionRepository;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.RandomSource;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.time.Clock;
import java.time.Duration;
import java.util.Objects;

public class StartMatchService implements StartMatch {

    private final SessionRepository sessions;
    private final Clock clock;
    private final RandomSource random;
    private final MatchTimer timer;
    private final MatchAnnouncer announcer;

    public StartMatchService(
            SessionRepository sessions,
            Clock clock,
            RandomSource random,
            MatchTimer timer,
            MatchAnnouncer announcer) {
        this.sessions = Objects.requireNonNull(sessions);
        this.clock = Objects.requireNonNull(clock);
        this.random = Objects.requireNonNull(random);
        this.timer = Objects.requireNonNull(timer);
        this.announcer = Objects.requireNonNull(announcer);
    }

    @Override
    public Session start(SessionCode code, PlayerId requester, Duration duration, Integer goalLimit) {
        Session started = sessions.update(code, session -> {
                    if (!session.isHost(requester)) {
                        throw new NotHostException();
                    }
                    session.startMatch(duration, goalLimit, clock.instant(), random);
                    return session.copy();
                })
                .orElseThrow(() -> new SessionNotFoundException(code));
        timer.watch(started);
        Announcements.safely(() -> announcer.matchStarted(started));
        return started;
    }
}
