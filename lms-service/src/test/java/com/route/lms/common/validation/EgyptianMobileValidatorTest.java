package com.route.lms.common.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class EgyptianMobileValidatorTest {

    private final EgyptianMobileValidator validator = new EgyptianMobileValidator();

    @ParameterizedTest
    @ValueSource(strings = {"01012345678", "01112345678", "01212345678", "01512345678"})
    void acceptsEgyptianNumbers(String phone) {
        assertThat(validator.isValid(phone, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "01312345678", "0101234567", "010123456789", "+201012345678", "0101234567a"})
    void rejectsOtherValues(String phone) {
        assertThat(validator.isValid(phone, null)).isFalse();
    }

    @Test
    void acceptsNullBecausePhoneIsOptional() {
        assertThat(validator.isValid(null, null)).isTrue();
    }
}
