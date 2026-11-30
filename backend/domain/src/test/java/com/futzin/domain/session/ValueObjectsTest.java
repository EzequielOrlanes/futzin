package com.futzin.domain.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ValueObjectsTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void playerIdIsRequired(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> new PlayerId(value));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void nicknameIsRequired(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> new Nickname(value));
    }

    @Test
    void nicknameIsTrimmed() {
        assertThat(new Nickname("  Zeca  ").value()).isEqualTo("Zeca");
    }

    @Test
    void nicknameAcceptsTheMaximumLength() {
        String longest = "a".repeat(Nickname.MAX_LENGTH);

        assertThat(new Nickname(longest).value()).isEqualTo(longest);
    }

    @Test
    void nicknameRejectsMoreThanTheMaximumLength() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new Nickname("a".repeat(Nickname.MAX_LENGTH + 1)));
    }

    @Test
    void sessionCodeAcceptsSixUppercaseLettersOrDigits() {
        assertThat(new SessionCode("AB12CD").value()).isEqualTo("AB12CD");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "AB12C", "AB12CDE", "ab12cd", "AB 2CD"})
    void sessionCodeRejectsOtherFormats(String value) {
        assertThatIllegalArgumentException().isThrownBy(() -> new SessionCode(value));
    }
}
