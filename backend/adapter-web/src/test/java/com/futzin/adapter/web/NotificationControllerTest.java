package com.futzin.adapter.web;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.futzin.application.port.in.SubscribeToNotifications;
import com.futzin.application.port.out.PushSubscription;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.SessionCode;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class NotificationControllerTest {

    private final SubscribeToNotifications notifications = mock(SubscribeToNotifications.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new NotificationController(notifications, new HeaderPlayerIdentity()))
            .setControllerAdvice(new ApiErrorHandler())
            .build();

    @Test
    void returnsThePublicKey() throws Exception {
        when(notifications.publicKey()).thenReturn(Optional.of("chave"));

        mvc.perform(get("/api/push/public-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicKey").value("chave"));
    }

    @Test
    void reportsWhenNotificationsAreOff() throws Exception {
        when(notifications.publicKey()).thenReturn(Optional.empty());

        mvc.perform(get("/api/push/public-key")).andExpect(status().isNotFound());
    }

    @Test
    void subscribesTheDevice() throws Exception {
        mvc.perform(subscribe(
                        "{\"endpoint\":\"https://push/1\",\"expirationTime\":null,"
                                + "\"keys\":{\"p256dh\":\"k\",\"auth\":\"a\"}}"))
                .andExpect(status().isNoContent());

        verify(notifications).subscribe(
                new SessionCode("FUT123"), new PlayerId("ana"), new PushSubscription("https://push/1", "k", "a"));
    }

    @Test
    void rejectsAnIncompleteSubscription() throws Exception {
        mvc.perform(subscribe("{\"endpoint\":\"https://push/1\"}")).andExpect(status().isBadRequest());

        verifyNoInteractions(notifications);
    }

    private static MockHttpServletRequestBuilder subscribe(String body) {
        return post("/api/sessions/fut123/subscriptions")
                .header(HeaderPlayerIdentity.HEADER, "ana")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }
}
