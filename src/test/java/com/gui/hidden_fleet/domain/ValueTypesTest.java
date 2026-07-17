package com.gui.hidden_fleet.domain;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;
class ValueTypesTest {

    @Test
    void shipTypesHaveCorrectSizes() {
        assertThat(ShipType.CARRIER.size()).isEqualTo(5);
        assertThat(ShipType.BATTLESHIP.size()).isEqualTo(4);
        assertThat(ShipType.CRUISER.size()).isEqualTo(3);
        assertThat(ShipType.SUBMARINE.size()).isEqualTo(3);
        assertThat(ShipType.DESTROYER.size()).isEqualTo(2);
    }

    @Test
    void shotResultFactoriesCarryOutcome() {
        assertThat(ShotResult.miss().outcome()).isEqualTo(ShotResult.Outcome.MISS);
        assertThat(ShotResult.hit().outcome()).isEqualTo(ShotResult.Outcome.HIT);
        ShotResult sunk = ShotResult.hitAndSunk(ShipType.DESTROYER);
        assertThat(sunk.outcome()).isEqualTo(ShotResult.Outcome.HIT_AND_SUNK);
        assertThat(sunk.sunkShip()).isEqualTo(ShipType.DESTROYER);
    }
}