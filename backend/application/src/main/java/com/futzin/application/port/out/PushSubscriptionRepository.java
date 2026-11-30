package com.futzin.application.port.out;

import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.SessionCode;
import java.util.List;

public interface PushSubscriptionRepository {

    /** Cada jogador tem uma inscrição por sessão; uma nova substitui a anterior. */
    void save(SessionCode code, PlayerId playerId, PushSubscription subscription);

    List<PushSubscription> findBySession(SessionCode code);

    /** Apaga a inscrição de todas as sessões. */
    void delete(PushSubscription subscription);
}
