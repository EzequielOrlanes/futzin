package com.futzin.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.futzin.application.port.out.CodeGenerator;
import com.futzin.domain.session.Nickname;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CreateSessionServiceTest {

    private static final PlayerId HOST = new PlayerId("host");
    private static final SessionCode FIRST = new SessionCode("AAAAAA");
    private static final SessionCode SECOND = new SessionCode("BBBBBB");

    private final FakeSessionRepository sessions = new FakeSessionRepository();

    @Test
    void savesASessionWithTheGeneratedCode() {
        Session created = service(() -> FIRST).create(HOST, Optional.empty(), 5);

        assertThat(created.code()).isEqualTo(FIRST);
        assertThat(created.isHost(HOST)).isTrue();
        assertThat(created.participants()).isEmpty();
        assertThat(sessions.findByCode(FIRST)).isPresent();
    }

    @Test
    void includesTheHostWhenTheyPlay() {
        service(() -> FIRST).create(HOST, Optional.of(new Nickname("Dono")), 5);

        assertThat(sessions.findByCode(FIRST).orElseThrow().participant(HOST)).isPresent();
    }

    @Test
    void usesTheChosenTeamSize() {
        Session created = service(() -> FIRST).create(HOST, Optional.empty(), 7);

        assertThat(created.teamSize()).isEqualTo(7);
    }

    @Test
    void generatesAnotherCodeWhenTheFirstIsTaken() {
        sessions.add(Session.organizedBy(FIRST, new PlayerId("outro")));
        Deque<SessionCode> codes = new ArrayDeque<>(Arrays.asList(FIRST, SECOND));

        Session created = service(codes::pop).create(HOST, Optional.empty(), 5);

        assertThat(created.code()).isEqualTo(SECOND);
        assertThat(sessions.findByCode(FIRST).orElseThrow().isHost(HOST)).isFalse();
    }

    @Test
    void givesUpAfterTooManyTakenCodes() {
        sessions.add(Session.organizedBy(FIRST, new PlayerId("outro")));

        assertThatIllegalStateException()
                .isThrownBy(() -> service(() -> FIRST).create(HOST, Optional.empty(), 5));
    }

    private CreateSessionService service(CodeGenerator codes) {
        return new CreateSessionService(sessions, codes, bound -> 0);
    }
}
