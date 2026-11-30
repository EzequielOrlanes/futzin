package com.futzin.application.port.in;

import com.futzin.application.port.out.PushSubscription;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.SessionCode;
import java.util.Optional;

public interface SubscribeToNotifications {

    /** Vazia se as notificações estiverem desligadas. */
    Optional<String> publicKey();

    /** Somente participantes e o anfitrião podem receber avisos da sessão. */
    void subscribe(SessionCode code, PlayerId playerId, PushSubscription subscription);
}
