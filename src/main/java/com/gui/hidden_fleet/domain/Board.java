package com.gui.hidden_fleet.domain;

import java.util.*;

public class Board {

    private final List<Ship> ships = new ArrayList<>();
    private final Set<Coordinate> shotsReceived = new HashSet<>();
    private boolean fleetPlaced = false;

    public void placeFleet(List<ShipPlacement> placements) {
        if (fleetPlaced) {
            throw new IllegalStateException("Fleet already placed");
        }
        validateComposition(placements);
        List<Ship> built = new ArrayList<>();
        Set<Coordinate> occupied = new HashSet<>();
        for (ShipPlacement p : placements) {
            Ship ship = new Ship(p.type(), p.origin(), p.orientation());
            for (Coordinate c : ship.cells()) {
                if (!occupied.add(c)) {
                    throw new IllegalArgumentException("Ships overlap at " + c);
                }
            }
            built.add(ship);
        }
        ships.addAll(built);
        fleetPlaced = true;
    }

    private void validateComposition(List<ShipPlacement> placements) {
        Set<ShipType> required = EnumSet.allOf(ShipType.class);
        Set<ShipType> given = EnumSet.noneOf(ShipType.class);
        for (ShipPlacement p : placements) {
            if (!given.add(p.type())) {
                throw new IllegalArgumentException("Duplicate ship type: " + p.type());
            }
        }
        if (!given.equals(required)) {
            throw new IllegalArgumentException("Fleet must contain exactly one of each ship type");
        }
    }

    public ShotResult receiveShot(Coordinate c) {
        if (!fleetPlaced) {
            throw new IllegalStateException("Fleet not placed");
        }
        if (!shotsReceived.add(c)) {
            throw new IllegalArgumentException("Cell already targeted: " + c);
        }
        for (Ship ship : ships) {
            if (ship.registerHit(c)) {
                return ship.isSunk() ? ShotResult.hitAndSunk(ship.type()) : ShotResult.hit();
            }
        }
        return ShotResult.miss();
    }

    public boolean allShipsSunk() {
        return fleetPlaced && ships.stream().allMatch(Ship::isSunk);
    }

    public boolean isFleetPlaced() { return fleetPlaced; }

    public Set<Coordinate> shotsReceived() { return Set.copyOf(shotsReceived); }

    public List<Ship> ships() { return List.copyOf(ships); }
}