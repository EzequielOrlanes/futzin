package com.futzin.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.futzin.domain.session.Nickname;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import com.futzin.domain.session.Team;
import org.junit.jupiter.api.Test;

class JoinSessionServiceTest {

    private static final SessionCode CODE = new SessionCode("FUT123");
    private static final PlayerId PLAYER = new PlayerId("player");

    private final FakeSessionRepository sessions = new FakeSessionRepository();
    private final JoinSessionService service = new JoinSessionService(sessions, bound -> 1);

    @Test
    void drawsThePlayerAndSavesTheSession() {
        sessions.add(Session.organizedBy(CODE, new PlayerId("host")));

        Session result = service.join(CODE, PLAYER, new Nickname("Zeca"));

        assertThat(result.participant(PLAYER).orElseThrow().team()).contains(Team.BLUE);
        assertThat(sessions.findByCode(CODE).orElseThrow().participant(PLAYER)).isPresent();
    }

    @Test
    void joiningTwiceDoesNotDuplicateThePlayer() {
        sessions.add(Session.organizedBy(CODE, new PlayerId("host")));

        service.join(CODE, PLAYER, new Nickname("Zeca"));
        Session result = service.join(CODE, PLAYER, new Nickname("Zeca"));

        assertThat(result.participants()).hasSize(1);
    }

    @Test
    void failsWhenTheSessionDoesNotExist() {
        assertThatThrownBy(() -> service.join(CODE, PLAYER, new Nickname("Zeca")))
                .isInstanceOf(SessionNotFoundException.class)
                .hasMessageContaining("FUT123");
    }
}
