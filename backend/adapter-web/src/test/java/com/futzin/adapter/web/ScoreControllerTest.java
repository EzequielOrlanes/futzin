package com.futzin.adapter.web;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.futzin.application.NotAllowedException;
import com.futzin.application.port.in.ScoreMatch;
import com.futzin.domain.session.Nickname;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ScoreControllerTest {

    private static final SessionCode CODE = new SessionCode("FUT123");
    private static final PlayerId ANA = new PlayerId("ana");

    private final ScoreMatch score = mock(ScoreMatch.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new ScoreController(
                    score, new HeaderPlayerIdentity(), Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)))
            .setControllerAdvice(new ApiErrorHandler())
            .build();

    @Test
    void addsAGoalAndReturnsTheScore() throws Exception {
        Session session = scored();
        when(score.addGoal(CODE, ANA, 1)).thenReturn(session);

        mvc.perform(withBody("/goals", "{\"player\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.red[0].number").value(1))
                .andExpect(jsonPath("$.match.redScore").value(1))
                .andExpect(jsonPath("$.match.blueScore").value(0))
                .andExpect(jsonPath("$.match.goals[0].id").value(1))
                .andExpect(jsonPath("$.match.goals[0].team").value("red"))
                .andExpect(jsonPath("$.match.goals[0].scorer").value(1))
                .andExpect(jsonPath("$.match.goals[0].assistant").doesNotExist());
    }

    @Test
    void addsAnAssist() throws Exception {
        when(score.addAssist(CODE, ANA, 3)).thenReturn(scored());

        mvc.perform(withBody("/assists", "{\"player\":3}")).andExpect(status().isOk());

        verify(score).addAssist(CODE, ANA, 3);
    }

    @Test
    void removesAGoalAndAnAssist() throws Exception {
        when(score.removeGoal(CODE, ANA, 4)).thenReturn(scored());
        when(score.removeAssist(CODE, ANA, 5)).thenReturn(scored());

        mvc.perform(delete("/api/sessions/fut123/match/goals/4").header(HeaderPlayerIdentity.HEADER, "ana"))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/sessions/FUT123/match/goals/5/assist").header(HeaderPlayerIdentity.HEADER, "ana"))
                .andExpect(status().isOk());

        verify(score).removeGoal(CODE, ANA, 4);
        verify(score).removeAssist(CODE, ANA, 5);
    }

    @Test
    void requiresThePlayerNumber() throws Exception {
        mvc.perform(withBody("/goals", "{}")).andExpect(status().isBadRequest());

        verifyNoInteractions(score);
    }

    @Test
    void forbidsChangingSomeoneElsesScore() throws Exception {
        when(score.addGoal(CODE, ANA, 2)).thenThrow(new NotAllowedException("Só os seus"));

        mvc.perform(withBody("/goals", "{\"player\":2}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Só os seus"));
    }

    @Test
    void requiresIdentification() throws Exception {
        mvc.perform(delete("/api/sessions/FUT123/match/goals/1")).andExpect(status().isUnauthorized());
    }

    private static MockHttpServletRequestBuilder withBody(String path, String body) {
        return post("/api/sessions/FUT123/match" + path)
                .header(HeaderPlayerIdentity.HEADER, "ana")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private static Session scored() {
        Session session = Session.organizedBy(CODE, new PlayerId("host"));
        session.join(ANA, new Nickname("Ana"), bound -> 0);
        session.join(new PlayerId("bia"), new Nickname("Bia"), bound -> 0);
        session.startMatch(Duration.ofMinutes(10), Instant.EPOCH, bound -> 0);
        session.recordGoal(1, Instant.EPOCH);
        return session;
    }
}
