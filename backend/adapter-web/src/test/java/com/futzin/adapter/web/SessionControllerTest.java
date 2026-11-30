package com.futzin.adapter.web;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.futzin.application.NotHostException;
import com.futzin.application.SessionNotFoundException;
import com.futzin.application.port.in.ChangeTeamSize;
import com.futzin.application.port.in.CreateSession;
import com.futzin.application.port.in.FinishMatch;
import com.futzin.application.port.in.JoinSession;
import com.futzin.application.port.in.StartMatch;
import com.futzin.application.port.in.ViewSession;
import com.futzin.domain.session.MatchNotAllowedException;
import com.futzin.domain.session.Nickname;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SessionControllerTest {

    private static final SessionCode CODE = new SessionCode("FUT123");
    private static final PlayerId HOST = new PlayerId("host");

    private static final Instant NOW = Instant.parse("2026-01-01T20:00:00Z");

    private final StartMatch startMatch = mock(StartMatch.class);
    private final FinishMatch finishMatch = mock(FinishMatch.class);
    private final ChangeTeamSize changeTeamSize = mock(ChangeTeamSize.class);
    private final CreateSession createSession = mock(CreateSession.class);
    private final JoinSession joinSession = mock(JoinSession.class);
    private final ViewSession viewSession = mock(ViewSession.class);

    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new SessionController(
                    createSession,
                    joinSession,
                    viewSession,
                    startMatch,
                    finishMatch,
                    changeTeamSize,
                    new HeaderPlayerIdentity(),
                    Clock.fixed(NOW, ZoneOffset.UTC)))
            .setControllerAdvice(new ApiErrorHandler())
            .build();

    @Test
    void createsASessionForAnOrganizer() throws Exception {
        when(createSession.create(HOST, Optional.empty(), 5)).thenReturn(Session.organizedBy(CODE, HOST));

        mvc.perform(post("/api/sessions")
                        .header(HeaderPlayerIdentity.HEADER, "host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/sessions/FUT123"))
                .andExpect(jsonPath("$.code").value("FUT123"))
                .andExpect(jsonPath("$.youAreHost").value(true))
                .andExpect(jsonPath("$.red").isEmpty());
    }

    @Test
    void createsASessionForAPlayingHost() throws Exception {
        Nickname nickname = new Nickname("Dono");
        when(createSession.create(HOST, Optional.of(nickname), 5))
                .thenReturn(Session.playedBy(CODE, HOST, nickname, bound -> 0));

        mvc.perform(post("/api/sessions")
                        .header(HeaderPlayerIdentity.HEADER, "host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hostNickname\":\"Dono\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.red[0].nickname").value("Dono"))
                .andExpect(jsonPath("$.red[0].you").value(true))
                .andExpect(jsonPath("$.red[0].host").value(true));
    }

    @Test
    void joinsASessionAcceptingALowercaseCode() throws Exception {
        PlayerId player = new PlayerId("player");
        Session session = Session.organizedBy(CODE, HOST);
        session.join(player, new Nickname("Zeca"), bound -> 1);
        when(joinSession.join(CODE, player, new Nickname("Zeca"))).thenReturn(session);

        mvc.perform(post("/api/sessions/fut123/participants")
                        .header(HeaderPlayerIdentity.HEADER, "player")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"Zeca\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.youAreHost").value(false))
                .andExpect(jsonPath("$.blue[0].nickname").value("Zeca"))
                .andExpect(jsonPath("$.blue[0].you").value(true))
                .andExpect(jsonPath("$.blue[0].id").doesNotExist());

        verify(joinSession).join(CODE, player, new Nickname("Zeca"));
    }

    @Test
    void showsASession() throws Exception {
        when(viewSession.view(CODE)).thenReturn(Session.organizedBy(CODE, HOST));

        mvc.perform(get("/api/sessions/FUT123").header(HeaderPlayerIdentity.HEADER, "player"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("FUT123"))
                .andExpect(jsonPath("$.queue").isEmpty());
    }

    @Test
    void startsAMatchAndReportsTheRemainingTime() throws Exception {
        Session session = Session.organizedBy(CODE, HOST);
        session.join(new PlayerId("a"), new Nickname("Ana"), bound -> 0);
        session.join(new PlayerId("b"), new Nickname("Bia"), bound -> 0);
        session.startMatch(Duration.ofMinutes(10), NOW.minusSeconds(60), bound -> 0);
        when(startMatch.start(CODE, HOST, Duration.ofMinutes(10), null)).thenReturn(session);

        mvc.perform(start("{\"durationMinutes\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.match.startedAt").value("2026-01-01T19:59:00Z"))
                .andExpect(jsonPath("$.match.durationSeconds").value(600))
                .andExpect(jsonPath("$.match.remainingMillis").value(540000));
    }

    @Test
    void startsAMatchWithAGoalLimitAndReportsWhenItIsReached() throws Exception {
        Session session = Session.organizedBy(CODE, HOST);
        session.join(new PlayerId("a"), new Nickname("Ana"), bound -> 0);
        session.join(new PlayerId("b"), new Nickname("Bia"), bound -> 0);
        session.startMatch(Duration.ofMinutes(10), 1, NOW, bound -> 0);
        session.recordGoal(1, NOW);
        when(startMatch.start(CODE, HOST, Duration.ofMinutes(10), 1)).thenReturn(session);

        mvc.perform(start("{\"durationMinutes\":10,\"goalLimit\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.match.goalLimit").value(1))
                .andExpect(jsonPath("$.match.goalLimitReached").value(true))
                .andExpect(jsonPath("$.match.finished").value(false));
    }

    @Test
    void requiresTheMatchDuration() throws Exception {
        mvc.perform(start("{}")).andExpect(status().isBadRequest());

        verifyNoInteractions(startMatch);
    }

    @Test
    void forbidsPlayersWhoAreNotTheHost() throws Exception {
        when(startMatch.start(CODE, HOST, Duration.ofMinutes(10), null)).thenThrow(new NotHostException());

        mvc.perform(start("{\"durationMinutes\":10}")).andExpect(status().isForbidden());
    }

    @Test
    void reportsWhenTheMatchCannotStart() throws Exception {
        when(startMatch.start(CODE, HOST, Duration.ofMinutes(10), null))
                .thenThrow(new MatchNotAllowedException("Já existe uma partida em andamento"));

        mvc.perform(start("{\"durationMinutes\":10}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe uma partida em andamento"));
    }

    private static MockHttpServletRequestBuilder start(String body) {
        return post("/api/sessions/FUT123/match")
                .header(HeaderPlayerIdentity.HEADER, "host")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    @Test
    void createsASessionWithTheChosenTeamSize() throws Exception {
        when(createSession.create(HOST, Optional.empty(), 7)).thenReturn(Session.organizedBy(CODE, HOST, 7));

        mvc.perform(post("/api/sessions")
                        .header(HeaderPlayerIdentity.HEADER, "host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"teamSize\":7}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.teamSize").value(7));
    }

    @Test
    void finishesTheMatchAndReportsTheSwap() throws Exception {
        Session session = Session.organizedBy(CODE, HOST, 1);
        session.join(new PlayerId("a"), new Nickname("Ana"), bound -> 0);
        session.join(new PlayerId("b"), new Nickname("Bia"), bound -> 0);
        session.join(new PlayerId("c"), new Nickname("Caio"), bound -> 0);
        session.startMatch(Duration.ofMinutes(10), NOW, bound -> 0);
        session.finishMatch(NOW, bound -> 0);
        when(finishMatch.finish(CODE, HOST)).thenReturn(session);

        mvc.perform(post("/api/sessions/FUT123/match/finish").header(HeaderPlayerIdentity.HEADER, "host"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.match.finished").value(true))
                .andExpect(jsonPath("$.match.remainingMillis").value(0))
                .andExpect(jsonPath("$.match.rotation.loser").value("red"))
                .andExpect(jsonPath("$.match.rotation.drawn").value(true))
                .andExpect(jsonPath("$.match.rotation.entered[0]").value(3))
                .andExpect(jsonPath("$.match.rotation.left[0]").value(1));
    }

    @Test
    void changesTheTeamSize() throws Exception {
        when(changeTeamSize.change(CODE, HOST, 3)).thenReturn(Session.organizedBy(CODE, HOST, 3));

        mvc.perform(post("/api/sessions/fut123/team-size")
                        .header(HeaderPlayerIdentity.HEADER, "host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"teamSize\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teamSize").value(3));
    }

    @Test
    void requiresTheTeamSizeToChangeIt() throws Exception {
        mvc.perform(post("/api/sessions/FUT123/team-size")
                        .header(HeaderPlayerIdentity.HEADER, "host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(changeTeamSize);
    }

    @Test
    void rejectsARequestWithoutIdentification() throws Exception {
        mvc.perform(get("/api/sessions/FUT123")).andExpect(status().isUnauthorized());

        verifyNoInteractions(viewSession);
    }

    @Test
    void rejectsABlankNickname() throws Exception {
        mvc.perform(post("/api/sessions/FUT123/participants")
                        .header(HeaderPlayerIdentity.HEADER, "player")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O apelido é obrigatório"));

        verifyNoInteractions(joinSession);
    }

    @Test
    void rejectsAMalformedCode() throws Exception {
        mvc.perform(get("/api/sessions/abc").header(HeaderPlayerIdentity.HEADER, "player"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reportsAnUnknownSession() throws Exception {
        when(viewSession.view(CODE)).thenThrow(new SessionNotFoundException(CODE));

        mvc.perform(get("/api/sessions/FUT123").header(HeaderPlayerIdentity.HEADER, "player"))
                .andExpect(status().isNotFound());
    }
}
