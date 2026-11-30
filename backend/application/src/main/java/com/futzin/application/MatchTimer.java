package com.futzin.application;

import com.futzin.application.port.out.SessionRepository;
import com.futzin.application.port.out.TaskScheduler;
import com.futzin.domain.session.Match;
import com.futzin.domain.session.RandomSource;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Encerra a partida sozinho quando o tempo acaba. */
public class MatchTimer {

    private static final long RETRY_MILLIS = 100;

    private final SessionRepository sessions;
    private final TaskScheduler scheduler;
    private final Clock clock;
    private final RandomSource random;
    private final MatchAnnouncer announcer;

    public MatchTimer(
            SessionRepository sessions,
            TaskScheduler scheduler,
            Clock clock,
            RandomSource random,
            MatchAnnouncer announcer) {
        this.sessions = Objects.requireNonNull(sessions);
        this.scheduler = Objects.requireNonNull(scheduler);
        this.clock = Objects.requireNonNull(clock);
        this.random = Objects.requireNonNull(random);
        this.announcer = Objects.requireNonNull(announcer);
    }

    void watch(Session session) {
        Match match = session.match().orElseThrow();
        SessionCode code = session.code();
        scheduler.schedule(match.endsAt(), () -> expire(code, match.startedAt()));
    }

    private void expire(SessionCode code, Instant startedAt) {
        Optional<Session> finished = sessions.update(code, session -> {
                    if (!isStillRunning(session, startedAt)) {
                        return null;
                    }
                    return session.finishMatchIfTimeIsUp(clock.instant(), random) ? session.copy() : null;
                });
        if (finished.isPresent()) {
            Announcements.safely(() -> announcer.matchEnded(finished.get(), true));
            return;
        }
        // O agendador pode disparar um instante antes da hora.
        sessions.findByCode(code)
                .filter(session -> isStillRunning(session, startedAt))
                .ifPresent(session -> scheduler.schedule(
                        clock.instant().plusMillis(RETRY_MILLIS), () -> expire(code, startedAt)));
    }

    /** Falso se a partida já foi encerrada ou substituída. */
    private static boolean isStillRunning(Session session, Instant startedAt) {
        return session.match()
                .filter(match -> match.startedAt().equals(startedAt) && !match.isFinished())
                .isPresent();
    }
}
