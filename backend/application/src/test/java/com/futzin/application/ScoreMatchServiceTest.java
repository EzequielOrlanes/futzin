package com.futzin.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.futzin.domain.session.Goal;
import com.futzin.domain.session.Nickname;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import com.futzin.domain.session.Team;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Ana (1) e Caio (3) no Vermelho; Bia (2) no Azul. */
class ScoreMatchServiceTest {

    private static final SessionCode CODE = new SessionCode("FUT123");
    private static final PlayerId HOST = new PlayerId("host");
    private static final PlayerId ANA = new PlayerId("ana");
    private static final PlayerId BIA = new PlayerId("bia");
    private static final PlayerId CAIO = new PlayerId("caio");

    private final FakeSessionRepository sessions = new FakeSessionRepository();
    private final ScoreMatchService service = new ScoreMatchService(sessions, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));

    @BeforeEach
    void startedMatch() {
        Session session = Session.organizedBy(CODE, HOST);
        session.join(ANA, new Nickname("Ana"), bound -> 0);
        session.join(BIA, new Nickname("Bia"), bound -> 0);
        session.join(CAIO, new Nickname("Caio"), bound -> 0);
        session.startMatch(Duration.ofMinutes(10), Instant.EPOCH, bound -> 0);
        sessions.add(session);
    }

    @Test
    void playersRecordTheirOwnGoalsAndAssists() {
        service.addGoal(CODE, ANA, 1);
        Session result = service.addAssist(CODE, CAIO, 3);

        assertThat(result.match().orElseThrow().goals()).containsExactly(new Goal(1, Team.RED, 1, 3));
        assertThat(goals()).hasSize(1);
    }

    @Test
    void hostRecordsForAnyone() {
        service.addGoal(CODE, HOST, 1);
        service.addAssist(CODE, HOST, 3);
        service.removeAssist(CODE, HOST, 1);
        service.removeGoal(CODE, HOST, 1);

        assertThat(goals()).isEmpty();
    }

    @Test
    void playersCannotRecordForOthers() {
        assertThatThrownBy(() -> service.addGoal(CODE, BIA, 1)).isInstanceOf(NotAllowedException.class);
        assertThatThrownBy(() -> service.addAssist(CODE, BIA, 3)).isInstanceOf(NotAllowedException.class);
        assertThat(goals()).isEmpty();
    }

    @Test
    void playersRemoveOnlyTheirOwnEntries() {
        service.addGoal(CODE, ANA, 1);
        service.addAssist(CODE, CAIO, 3);

        assertThatThrownBy(() -> service.removeGoal(CODE, CAIO, 1)).isInstanceOf(NotAllowedException.class);
        assertThatThrownBy(() -> service.removeAssist(CODE, ANA, 1)).isInstanceOf(NotAllowedException.class);

        service.removeAssist(CODE, CAIO, 1);
        service.removeGoal(CODE, ANA, 1);
        assertThat(goals()).isEmpty();
    }

    @Test
    void outsidersCannotRemoveUnknownGoals() {
        assertThatThrownBy(() -> service.removeGoal(CODE, BIA, 99)).isInstanceOf(NotAllowedException.class);
    }

    @Test
    void failsWhenTheSessionDoesNotExist() {
        assertThatThrownBy(() -> service.addGoal(new SessionCode("ZZZZZZ"), ANA, 1))
                .isInstanceOf(SessionNotFoundException.class);
    }

    private List<Goal> goals() {
        return sessions.findByCode(CODE).orElseThrow().match().orElseThrow().goals();
    }
}
