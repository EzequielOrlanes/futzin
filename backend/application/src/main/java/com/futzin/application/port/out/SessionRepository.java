package com.futzin.application.port.out;

import com.futzin.domain.session.Session;
import com.futzin.domain.session.SessionCode;
import java.util.Optional;
import java.util.function.Function;

public interface SessionRepository {

    /** Grava uma sessão nova. Retorna {@code false}, sem gravar, se o código já estiver em uso. */
    boolean add(Session session);

    Optional<Session> findByCode(SessionCode code);

    /**
     * Aplica a alteração de forma atômica e grava o resultado. Se a alteração lançar uma exceção,
     * nada é gravado. A implementação pode executar a alteração mais de uma vez em caso de conflito,
     * por isso ela não deve ter efeitos fora da sessão recebida.
     *
     * @return o resultado da alteração, ou vazio se a sessão não existir
     */
    <T> Optional<T> update(SessionCode code, Function<Session, T> change);
}
