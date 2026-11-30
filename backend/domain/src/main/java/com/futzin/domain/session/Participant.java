package com.futzin.domain.session;

import java.util.Objects;
import java.util.Optional;

/** Jogador dentro de uma sessão: titular de um time ou reserva na fila. */
public final class Participant {

    private final int number;
    private final PlayerId id;
    private final Nickname nickname;
    private final Team team;

    private Participant(int number, PlayerId id, Nickname nickname, Team team) {
        this.number = number;
        this.id = Objects.requireNonNull(id);
        this.nickname = Objects.requireNonNull(nickname);
        this.team = team;
    }

    static Participant starter(int number, PlayerId id, Nickname nickname, Team team) {
        return new Participant(number, id, nickname, Objects.requireNonNull(team));
    }

    static Participant reserve(int number, PlayerId id, Nickname nickname) {
        return new Participant(number, id, nickname, null);
    }

    /** Número público na sessão, pela ordem de chegada. Diferente do id, pode ser mostrado a todos. */
    public int number() {
        return number;
    }

    public PlayerId id() {
        return id;
    }

    public Nickname nickname() {
        return nickname;
    }

    /** Vazio quando o jogador está na fila. */
    public Optional<Team> team() {
        return Optional.ofNullable(team);
    }

    public boolean isReserve() {
        return team == null;
    }
}
