package com.futzin.application;

import com.futzin.application.port.in.JoinSession;
import com.futzin.application.port.out.SessionRepository;
import com.futzin.domain.session.Nickname;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.RandomSource;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.util.Objects;

public class JoinSessionService implements JoinSession {

    private final SessionRepository sessions;
    private final RandomSource random;

    public JoinSessionService(SessionRepository sessions, RandomSource random) {
        this.sessions = Objects.requireNonNull(sessions);
        this.random = Objects.requireNonNull(random);
    }

    @Override
    public Session join(SessionCode code, PlayerId playerId, Nickname nickname) {
        return sessions.update(code, session -> {
                    session.join(playerId, nickname, random);
                    return session.copy();
                })
                .orElseThrow(() -> new SessionNotFoundException(code));
    }
}
