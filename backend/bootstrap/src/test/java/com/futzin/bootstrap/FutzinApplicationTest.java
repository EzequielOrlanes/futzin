package com.futzin.bootstrap;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.futzin.application.port.out.SessionRepository;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.SessionCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Teste de integração: a aplicação inteira com os adapters locais. */
@SpringBootTest
@ActiveProfiles("local")
class FutzinApplicationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private SessionRepository sessions;

    @Test
    void elevenPlayersMakeFiveAgainstFiveAndOneInTheQueue() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
        String location = mvc.perform(post("/api/sessions")
                        .header("X-Player-Id", "host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getHeader("Location");

        for (int n = 1; n <= 11; n++) {
            mvc.perform(post(location + "/participants")
                            .header("X-Player-Id", "player-" + n)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nickname\":\"Jogador " + n + "\"}"))
                    .andExpect(status().isOk());
        }

        mvc.perform(get(location).header("X-Player-Id", "player-11"))
                .andExpect(jsonPath("$.red.length()").value(5))
                .andExpect(jsonPath("$.blue.length()").value(5))
                .andExpect(jsonPath("$.queue.length()").value(1))
                .andExpect(jsonPath("$.queue[0].you").value(true));

        SessionCode code = new SessionCode(location.substring(location.lastIndexOf('/') + 1));
        org.assertj.core.api.Assertions.assertThat(sessions.findByCode(code).orElseThrow()
                .isHost(new PlayerId("host"))).isTrue();
    }

    @Test
    void allowsTheLocalFrontEnd() throws Exception {
        MockMvcBuilders.webAppContextSetup(context).build()
                .perform(options("/api/sessions")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }
}
