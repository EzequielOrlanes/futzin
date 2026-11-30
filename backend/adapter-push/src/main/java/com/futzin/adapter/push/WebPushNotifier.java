package com.futzin.adapter.push;

import com.futzin.application.port.out.Notification;
import com.futzin.application.port.out.PlayerNotifier;
import com.futzin.application.port.out.PushSubscription;
import com.zerodeplibs.webpush.VAPIDKeyPair;
import com.zerodeplibs.webpush.httpclient.StandardHttpClientRequestPreparer;
import java.lang.System.Logger.Level;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import tools.jackson.databind.ObjectMapper;

/** Envia notificações pelo padrão Web Push, assinadas com as chaves VAPID. */
public class WebPushNotifier implements PlayerNotifier {

    /**
     * O endereço de entrega vem do cliente. Só enviamos aos serviços conhecidos, para que o servidor
     * não seja usado para acessar endereços arbitrários.
     */
    private static final List<String> PUSH_HOSTS = List.of(
            "fcm.googleapis.com", "push.services.mozilla.com", "web.push.apple.com", "notify.windows.com");

    private static final System.Logger LOG = System.getLogger(WebPushNotifier.class.getName());

    private final VAPIDKeyPair keys;
    private final String publicKey;
    private final String subject;
    private final Function<HttpRequest, CompletableFuture<HttpResponse<String>>> http;
    private final ObjectMapper json = new ObjectMapper();

    /**
     * @param subject contato do responsável pelo servidor, como URL https ou mailto
     * @param http executa a requisição sem seguir redirecionamentos
     */
    public WebPushNotifier(
            VapidKeys vapidKeys,
            String subject,
            Function<HttpRequest, CompletableFuture<HttpResponse<String>>> http) {
        this.keys = vapidKeys.keyPair();
        this.publicKey = vapidKeys.publicKey();
        this.subject = Objects.requireNonNull(subject);
        this.http = Objects.requireNonNull(http);
    }

    @Override
    public Optional<String> publicKey() {
        return Optional.of(publicKey);
    }

    @Override
    public boolean supports(PushSubscription subscription) {
        URI uri;
        try {
            uri = URI.create(subscription.endpoint());
        } catch (IllegalArgumentException invalid) {
            return false;
        }
        String host = uri.getHost();
        return "https".equals(uri.getScheme())
                && host != null
                && uri.getUserInfo() == null
                && (uri.getPort() == -1 || uri.getPort() == 443)
                && PUSH_HOSTS.stream().anyMatch(known -> host.equals(known) || host.endsWith("." + known));
    }

    @Override
    public CompletionStage<Delivery> send(PushSubscription subscription, Notification notification) {
        if (!supports(subscription)) {
            return CompletableFuture.completedFuture(Delivery.EXPIRED);
        }
        try {
            return http.apply(request(subscription, notification))
                    .thenApply(response -> delivery(response.statusCode()))
                    .exceptionally(this::failed);
        } catch (RuntimeException failure) {
            return CompletableFuture.completedFuture(failed(failure));
        }
    }

    private HttpRequest request(PushSubscription subscription, Notification notification) {
        var keysOfDevice = new com.zerodeplibs.webpush.PushSubscription.Keys();
        keysOfDevice.setP256dh(subscription.p256dh());
        keysOfDevice.setAuth(subscription.auth());
        var target = new com.zerodeplibs.webpush.PushSubscription();
        target.setEndpoint(subscription.endpoint());
        target.setKeys(keysOfDevice);

        return StandardHttpClientRequestPreparer.getBuilder()
                .pushSubscription(target)
                .vapidJWTExpiresAfter(15, TimeUnit.MINUTES)
                .vapidJWTSubject(subject)
                .pushMessage(json.writeValueAsString(notification))
                // Um aviso de partida perde o sentido depois de alguns minutos.
                .ttl(5, TimeUnit.MINUTES)
                .urgencyHigh()
                .build(keys)
                .toRequestBuilder()
                .timeout(Duration.ofSeconds(15))
                .build();
    }

    private static Delivery delivery(int status) {
        if (status >= 200 && status < 300) {
            return Delivery.SENT;
        }
        if (status == 404 || status == 410) {
            return Delivery.EXPIRED;
        }
        LOG.log(Level.WARNING, "O serviço de notificações respondeu {0}", status);
        return Delivery.FAILED;
    }

    private Delivery failed(Throwable failure) {
        LOG.log(Level.WARNING, "Falha ao enviar notificação", failure);
        return Delivery.FAILED;
    }
}
