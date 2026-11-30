package com.futzin.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RandomCodeGeneratorTest {

    @Test
    void buildsTheCodeFromTheRandomSource() {
        int[] next = {0};

        String code = new RandomCodeGenerator(bound -> next[0]++).generate().value();

        assertThat(code).isEqualTo("ABCDEF");
    }

    @Test
    void avoidsConfusingCharacters() {
        assertThat(RandomCodeGenerator.ALPHABET).doesNotContain("0", "O", "1", "I");
    }
}
