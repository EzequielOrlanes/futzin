package com.futzin.application;

import com.futzin.application.port.in.CreateSession;
import com.futzin.application.port.out.CodeGenerator;
import com.futzin.application.port.out.SessionRepository;
import com.futzin.domain.session.Nickname;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.RandomSource;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.util.Objects;
import java.util.Optional;

public class CreateSessionService implements CreateSession {

    static final int MAX_CODE_ATTEMPTS = 10;

    private final SessionRepository sessions;
    private final CodeGenerator codes;
    private final RandomSource random;

    public CreateSessionService(SessionRepository sessions, CodeGenerator codes, RandomSource random) {
        this.sessions = Objects.requireNonNull(sessions);
        this.codes = Objects.requireNonNull(codes);
        this.random = Objects.requireNonNull(random);
    }

    @Override
    public Session create(PlayerId hostId, Optional<Nickname> hostNickname, int teamSize) {
        for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
            SessionCode code = codes.generate();
            Session session = hostNickname
                    .map(nickname -> Session.playedBy(code, hostId, nickname, teamSize, random))
                    .orElseGet(() -> Session.organizedBy(code, hostId, teamSize));
            if (sessions.add(session)) {
                return session;
            }
        }
        throw new IllegalStateException("Não foi possível gerar um código de sessão livre");
    }
}
