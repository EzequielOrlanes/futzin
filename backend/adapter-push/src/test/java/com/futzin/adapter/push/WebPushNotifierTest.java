package com.futzin.adapter.push;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.futzin.application.port.out.Notification;
import com.futzin.application.port.out.PlayerNotifier.Delivery;
import com.futzin.application.port.out.PushSubscription;
import java.io.IOException;
import java.math.BigInteger;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class WebPushNotifierTest {

    private static final Notification NOTIFICATION = new Notification("Título", "Texto", "/j/FUT123");

    private final List<HttpRequest> requests = new ArrayList<>();
    private final String serverKey;
    private final String serverPrivateKey;
    private CompletableFuture<HttpResponse<String>> answer = response(201);

    WebPushNotifierTest() throws Exception {
        KeyPair pair = keyPair();
        serverKey = base64(uncompressed((ECPublicKey) pair.getPublic()));
        serverPrivateKey = base64(fixed(((ECPrivateKey) pair.getPrivate()).getS()));
    }

    @Test
    void sendsAnEncryptedAndSignedRequest() throws Exception {
        Delivery delivery = send(subscription("https://fcm.googleapis.com/fcm/send/abc"));

        assertThat(delivery).isEqualTo(Delivery.SENT);
        HttpRequest request = requests.get(0);
        assertThat(request.method()).isEqualTo("POST");
        assertThat(request.uri()).hasToString("https://fcm.googleapis.com/fcm/send/abc");
        assertThat(request.headers().firstValue("Authorization")).hasValueSatisfying(
                value -> assertThat(value).startsWith("vapid t=").contains("k=" + serverKey));
        assertThat(request.headers().firstValue("Content-Encoding")).contains("aes128gcm");
        assertThat(request.headers().firstValue("TTL")).contains("300");
        assertThat(request.headers().firstValue("Urgency")).contains("high");
        assertThat(request.bodyPublisher().orElseThrow().contentLength()).isPositive();
    }

    @ParameterizedTest
    @CsvSource({"200, SENT", "201, SENT", "404, EXPIRED", "410, EXPIRED", "429, FAILED", "500, FAILED"})
    void interpretsTheServiceResponse(int status, Delivery expected) throws Exception {
        answer = response(status);

        assertThat(send(subscription("https://fcm.googleapis.com/x"))).isEqualTo(expected);
    }

    @Test
    void reportsNetworkFailures() throws Exception {
        answer = CompletableFuture.failedFuture(new IOException("sem rede"));

        assertThat(send(subscription("https://fcm.googleapis.com/x"))).isEqualTo(Delivery.FAILED);
    }

    @Test
    void reportsInvalidDeviceKeys() {
        var invalid = new PushSubscription("https://fcm.googleapis.com/x", "abc", "def");

        assertThat(send(invalid)).isEqualTo(Delivery.FAILED);
        assertThat(requests).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "https://fcm.googleapis.com/fcm/send/abc",
        "https://updates.push.services.mozilla.com/wpush/v2/abc",
        "https://web.push.apple.com/abc",
        "https://wns2-bn3p.notify.windows.com/w/?token=abc"
    })
    void supportsKnownPushServices(String endpoint) {
        assertThat(notifier().supports(new PushSubscription(endpoint, "k", "a"))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "http://fcm.googleapis.com/x",
        "https://localhost/x",
        "https://169.254.169.254/x",
        "https://fcm.googleapis.com.evil.test/x",
        "https://evilfcm.googleapis.com.test/x",
        "https://user@fcm.googleapis.com/x",
        "https://fcm.googleapis.com:8443/x",
        "not a url"
    })
    void refusesOtherAddresses(String endpoint) throws Exception {
        PushSubscription subscription = new PushSubscription(endpoint, "k", "a");

        assertThat(notifier().supports(subscription)).isFalse();
        assertThat(send(subscription)).isEqualTo(Delivery.EXPIRED);
        assertThat(requests).isEmpty();
    }

    @Test
    void exposesThePublicKey() {
        assertThat(notifier().publicKey()).contains(serverKey);
    }

    @Test
    void rejectsMalformedServerKeys() {
        assertThatIllegalArgumentException().isThrownBy(() -> VapidKeys.of("###", serverPrivateKey));
    }

    private Delivery send(PushSubscription subscription) {
        return notifier().send(subscription, NOTIFICATION).toCompletableFuture().join();
    }

    private WebPushNotifier notifier() {
        return new WebPushNotifier(
                VapidKeys.of(serverKey, serverPrivateKey), "https://futzin.example", request -> {
                    requests.add(request);
                    return answer;
                });
    }

    private static PushSubscription subscription(String endpoint) throws Exception {
        ECPublicKey device = (ECPublicKey) keyPair().getPublic();
        return new PushSubscription(endpoint, base64(uncompressed(device)), base64(new byte[16]));
    }

    @SuppressWarnings("unchecked")
    private static CompletableFuture<HttpResponse<String>> response(int status) {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(status);
        return CompletableFuture.completedFuture(response);
    }

    private static KeyPair keyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        return generator.generateKeyPair();
    }

    private static byte[] uncompressed(ECPublicKey key) {
        byte[] bytes = new byte[65];
        bytes[0] = 4;
        System.arraycopy(fixed(key.getW().getAffineX()), 0, bytes, 1, 32);
        System.arraycopy(fixed(key.getW().getAffineY()), 0, bytes, 33, 32);
        return bytes;
    }

    private static byte[] fixed(BigInteger value) {
        byte[] source = value.toByteArray();
        byte[] result = new byte[32];
        int length = Math.min(source.length, 32);
        System.arraycopy(source, source.length - length, result, 32 - length, length);
        return result;
    }

    private static String base64(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
