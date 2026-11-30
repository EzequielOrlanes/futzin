package com.futzin.application;

import com.futzin.application.port.in.ChangeTeamSize;
import com.futzin.application.port.out.SessionRepository;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.RandomSource;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.time.Clock;
import java.util.Objects;

public class ChangeTeamSizeService implements ChangeTeamSize {

    private final SessionRepository sessions;
    private final Clock clock;
    private final RandomSource random;

    public ChangeTeamSizeService(SessionRepository sessions, Clock clock, RandomSource random) {
        this.sessions = Objects.requireNonNull(sessions);
        this.clock = Objects.requireNonNull(clock);
        this.random = Objects.requireNonNull(random);
    }

    @Override
    public Session change(SessionCode code, PlayerId requester, int teamSize) {
        return sessions.update(code, session -> {
                    if (!session.isHost(requester)) {
                        throw new NotHostException();
                    }
                    session.changeTeamSize(teamSize, clock.instant(), random);
                    return session.copy();
                })
                .orElseThrow(() -> new SessionNotFoundException(code));
    }
}
