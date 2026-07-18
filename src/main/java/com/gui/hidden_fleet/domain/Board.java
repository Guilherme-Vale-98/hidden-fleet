package com.gui.hidden_fleet.domain;

import java.util.*;

public class Board {

    private final List<Ship> ships = new ArrayList<>();
    private final Set<Coordinate> shotsReceived = new HashSet<>();
    private boolean fleetPlaced = false;

    public Result<Void> placeFleet(List<ShipPlacement> placements) {
        if (fleetPlaced) {
            return Result.err("Fleet already placed");
        }
        Result<Void> composition = validateComposition(placements);
        if (composition instanceof Result.Err<Void>) {
            return composition;
        }
        List<Ship> built = new ArrayList<>();
        Set<Coordinate> occupied = new HashSet<>();
        for (ShipPlacement p : placements) {
            if (!fitsOnBoard(p)) {
                return Result.err("Ship runs off the board: " + p.type());
            }
            Ship ship = new Ship(p.type(), p.origin(), p.orientation());
            for (Coordinate c : ship.cells()) {
                if (!occupied.add(c)) {
                    return Result.err("Ships overlap at " + c);
                }
            }
            built.add(ship);
        }
        ships.addAll(built);
        fleetPlaced = true;
        return Result.ok(null);
    }

    private static boolean fitsOnBoard(ShipPlacement p) {
        int endCol = p.origin().col() + (p.orientation() == Orientation.HORIZONTAL ? p.type().size() - 1 : 0);
        int endRow = p.origin().row() + (p.orientation() == Orientation.VERTICAL ? p.type().size() - 1 : 0);
        return endCol <= 9 && endRow <= 9;
    }

    private Result<Void> validateComposition(List<ShipPlacement> placements) {
        Set<ShipType> required = EnumSet.allOf(ShipType.class);
        Set<ShipType> given = EnumSet.noneOf(ShipType.class);
        for (ShipPlacement p : placements) {
            if (!given.add(p.type())) {
                return Result.err("Duplicate ship type: " + p.type());
            }
        }
        if (!given.equals(required)) {
            return Result.err("Fleet must contain exactly one of each ship type");
        }
        return Result.ok(null);
    }

    public Result<ShotResult> receiveShot(Coordinate c) {
        if (!fleetPlaced) {
            throw new IllegalStateException("Fleet not placed");
        }
        if (!shotsReceived.add(c)) {
            return Result.err("Cell already targeted: " + c);
        }
        for (Ship ship : ships) {
            if (ship.registerHit(c)) {
                return Result.ok(ship.isSunk() ? ShotResult.hitAndSunk(ship.type()) : ShotResult.hit());
            }
        }
        return Result.ok(ShotResult.miss());
    }

    public boolean allShipsSunk() {
        return fleetPlaced && ships.stream().allMatch(Ship::isSunk);
    }

    public boolean isFleetPlaced() { return fleetPlaced; }

    public Set<Coordinate> shotsReceived() { return Set.copyOf(shotsReceived); }

    public List<Ship> ships() { return List.copyOf(ships); }
}
