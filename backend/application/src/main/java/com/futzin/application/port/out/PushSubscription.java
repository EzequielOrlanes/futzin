package com.futzin.application.port.out;

/** Endereço de entrega de notificações de um aparelho. */
public record PushSubscription(String endpoint, String p256dh, String auth) {

    public PushSubscription {
        if (isBlank(endpoint) || isBlank(p256dh) || isBlank(auth)) {
            throw new IllegalArgumentException("A inscrição de notificações está incompleta");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
