package com.futzin.bootstrap;

import com.futzin.application.port.out.CodeGenerator;
import com.futzin.domain.session.RandomSource;
import com.futzin.domain.session.SessionCode;

/** Gera códigos sem caracteres que se confundem na leitura: 0, O, 1 e I. */
class RandomCodeGenerator implements CodeGenerator {

    static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int LENGTH = 6;

    private final RandomSource random;

    RandomCodeGenerator(RandomSource random) {
        this.random = random;
    }

    @Override
    public SessionCode generate() {
        StringBuilder code = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return new SessionCode(code.toString());
    }
}
