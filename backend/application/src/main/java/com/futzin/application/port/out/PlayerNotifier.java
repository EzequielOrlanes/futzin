package com.futzin.application.port.out;

import java.util.Optional;
import java.util.concurrent.CompletionStage;

public interface PlayerNotifier {

    enum Delivery {
        SENT,
        /** A inscrição não vale mais e deve ser apagada. */
        EXPIRED,
        FAILED
    }

    /** Chave pública que o front usa para se inscrever; vazia se as notificações estiverem desligadas. */
    Optional<String> publicKey();

    /** Se o endereço pertence a um serviço de notificações para o qual é seguro enviar. */
    boolean supports(PushSubscription subscription);

    /** Envia sem bloquear quem chamou. */
    CompletionStage<Delivery> send(PushSubscription subscription, Notification notification);
}
