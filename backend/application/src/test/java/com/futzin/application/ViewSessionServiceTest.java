package com.futzin.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import org.junit.jupiter.api.Test;

class ViewSessionServiceTest {

    private static final SessionCode CODE = new SessionCode("FUT123");

    private final FakeSessionRepository sessions = new FakeSessionRepository();
    private final ViewSessionService service = new ViewSessionService(sessions);

    @Test
    void returnsTheSession() {
        sessions.add(Session.organizedBy(CODE, new PlayerId("host")));

        assertThat(service.view(CODE).code()).isEqualTo(CODE);
    }

    @Test
    void failsWhenTheSessionDoesNotExist() {
        assertThatThrownBy(() -> service.view(CODE)).isInstanceOf(SessionNotFoundException.class);
    }
}
