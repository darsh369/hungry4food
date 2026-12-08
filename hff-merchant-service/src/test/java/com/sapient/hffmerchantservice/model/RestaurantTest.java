package com.sapient.hffmerchantservice.model;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

class RestaurantTest {

    private Restaurant hours(int open, int close) {
        Restaurant r = new Restaurant();
        r.setOpensAt(LocalTime.of(open, 0));
        r.setClosesAt(LocalTime.of(close, 0));
        return r;
    }

    @Test
    void normalHours() {
        Restaurant r = hours(10, 22);
        assertThat(r.isOpenAt(LocalTime.of(12, 0))).isTrue();
        assertThat(r.isOpenAt(LocalTime.of(22, 0))).isFalse();
        assertThat(r.isOpenAt(LocalTime.of(9, 59))).isFalse();
    }

    @Test
    void closesAfterMidnight() {
        Restaurant r = hours(18, 2);
        assertThat(r.isOpenAt(LocalTime.of(23, 30))).isTrue();
        assertThat(r.isOpenAt(LocalTime.of(1, 0))).isTrue();
        assertThat(r.isOpenAt(LocalTime.of(12, 0))).isFalse();
    }

    @Test
    void sameOpenAndCloseMeansAllDay() {
        assertThat(hours(0, 0).isOpenAt(LocalTime.of(3, 0))).isTrue();
    }
}
