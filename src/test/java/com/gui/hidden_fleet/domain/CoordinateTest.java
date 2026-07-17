package com.gui.hidden_fleet.domain;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
class CoordinateTest {

    @Test
    void parsesAlgebraicNotation() {
        Coordinate c = Coordinate.parse("C4");
        assertThat(c.col()).isEqualTo(2);
        assertThat(c.row()).isEqualTo(3);
    }

    @Test
    void isCaseInsensitive() {
        assertThat(Coordinate.parse("c4")).isEqualTo(Coordinate.parse("C4"));
    }

    @Test
    void roundTripsThroughToString() {
        assertThat(Coordinate.parse("J10").toString()).isEqualTo("J10");
        assertThat(Coordinate.parse("A1").toString()).isEqualTo("A1");
    }

    @Test
    void rejectsOutOfBoundsColumn() {
        assertThatThrownBy(() -> Coordinate.parse("K1"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsOutOfBoundsRow() {
        assertThatThrownBy(() -> new Coordinate(0, 10))
                .isInstanceOf(IllegalArgumentException.class);
    }
}