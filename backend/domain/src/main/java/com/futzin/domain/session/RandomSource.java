package com.futzin.domain.session;

/** Porta de saída para a aleatoriedade do sorteio. */
@FunctionalInterface
public interface RandomSource {

    /** Retorna um número entre 0 (inclusive) e {@code bound} (exclusive). */
    int nextInt(int bound);
}
