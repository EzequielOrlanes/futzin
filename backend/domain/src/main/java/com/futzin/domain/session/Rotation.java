package com.futzin.domain.session;

import java.util.List;
import java.util.Objects;

/**
 * A troca feita ao fim de uma partida.
 *
 * @param loser time que recebeu os primeiros reservas
 * @param drawn se a partida empatou e o perdedor foi sorteado
 * @param entered números de quem saiu da reserva para o campo
 * @param left números de quem saiu do campo para a reserva
 */
public record Rotation(Team loser, boolean drawn, List<Integer> entered, List<Integer> left) {

    public Rotation {
        Objects.requireNonNull(loser);
        entered = List.copyOf(entered);
        left = List.copyOf(left);
    }
}
