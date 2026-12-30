package io.github.arthursouto.claraapi.customers.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class PhoneNumberTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "5551988887777", "555188887777", "+55 (51) 98888-7777", "(51) 8888-7777", "051 98888 7777"})
    void readsEveryWayOfWritingAMobileAsTheSameNumber(String text) {
        assertThat(PhoneNumber.of(text)).isEqualTo(PhoneNumber.of("555188887777"));
    }

    @Test
    void keepsNumbersOfOtherAreasApart() {
        assertThat(PhoneNumber.of("11 98888-7777")).isNotEqualTo(PhoneNumber.of("51 98888-7777"));
    }
}
