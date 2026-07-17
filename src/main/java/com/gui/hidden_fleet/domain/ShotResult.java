package com.gui.hidden_fleet.domain;


public record ShotResult(Outcome outcome, ShipType sunkShip) {

    public enum Outcome { MISS, HIT, HIT_AND_SUNK }

    public static ShotResult miss() { return new ShotResult(Outcome.MISS, null); }

    public static ShotResult hit() { return new ShotResult(Outcome.HIT, null); }

    public static ShotResult hitAndSunk(ShipType sunkShip) {
        return new ShotResult(Outcome.HIT_AND_SUNK, sunkShip);
    }
}