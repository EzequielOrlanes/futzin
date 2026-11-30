package com.futzin.application.port.in;

import com.futzin.domain.session.Nickname;
import com.futzin.domain.session.PlayerId;
import com.futzin.domain.session.Session;
import java.util.Optional;

public interface CreateSession {

    /**
     * @param hostNickname presente quando o anfitrião também joga; vazio quando apenas organiza
     * @param teamSize quantos jogam de cada lado
     */
    Session create(PlayerId hostId, Optional<Nickname> hostNickname, int teamSize);
}
