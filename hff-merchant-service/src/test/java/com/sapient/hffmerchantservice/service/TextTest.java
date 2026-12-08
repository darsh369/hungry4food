package com.sapient.hffmerchantservice.service;

import org.junit.jupiter.api.Test;

import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class TextTest {

    @Test
    void regexMetacharactersAreMatchedLiterally() {
        String escaped = Text.escapeRegex(".*");
        assertThat(Pattern.compile(escaped).matcher("anything").find()).isFalse();
        assertThat(Pattern.compile(escaped).matcher("a.*b").find()).isTrue();
    }

    @Test
    void catastrophicPatternBecomesHarmless() {
        String escaped = Text.escapeRegex("(a+)+$");
        assertThat(escaped).isEqualTo("\\(a\\+\\)\\+\\$");
    }

    @Test
    void longQueriesAreTruncated() {
        assertThat(Text.escapeRegex("x".repeat(500))).hasSize(50);
    }

    @Test
    void citiesAreNormalised() {
        assertThat(Text.cityKey("  BengaLuru ")).isEqualTo("bengaluru");
        assertThat(Text.displayCity("  new   delhi ")).isEqualTo("New Delhi");
    }
}
