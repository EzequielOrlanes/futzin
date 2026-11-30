package com.futzin.adapter.web;

import com.futzin.application.port.in.SubscribeToNotifications;
import com.futzin.application.port.out.PushSubscription;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.SessionCode;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificationController {

    public record PublicKeyResponse(String publicKey) {
    }

    /** O mesmo formato de {@code PushSubscription.toJSON()} do navegador. */
    public record SubscriptionRequest(String endpoint, Keys keys) {

        public record Keys(String p256dh, String auth) {
        }
    }

    private final SubscribeToNotifications notifications;
    private final PlayerIdentity identity;

    public NotificationController(SubscribeToNotifications notifications, PlayerIdentity identity) {
        this.notifications = notifications;
        this.identity = identity;
    }

    /** Responde 404 quando as notificações estão desligadas. */
    @GetMapping("/api/push/public-key")
    public ResponseEntity<PublicKeyResponse> publicKey() {
        return ResponseEntity.of(notifications.publicKey().map(PublicKeyResponse::new));
    }

    @PostMapping("/api/sessions/{code}/subscriptions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void subscribe(
            @PathVariable String code, @RequestBody SubscriptionRequest body, HttpServletRequest request) {
        PlayerId player = identity.resolve(request);
        if (body.keys() == null) {
            throw new IllegalArgumentException("A inscrição de notificações está incompleta");
        }
        notifications.subscribe(
                new SessionCode(code.toUpperCase(Locale.ROOT)),
                player,
                new PushSubscription(body.endpoint(), body.keys().p256dh(), body.keys().auth()));
    }
}
