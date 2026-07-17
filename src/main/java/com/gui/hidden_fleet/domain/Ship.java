package com.gui.hidden_fleet.domain;


import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Ship {

    private final ShipType type;
    private final List<Coordinate> cells;
    private final Set<Coordinate> hits = new HashSet<>();

    public Ship(ShipType type, Coordinate origin, Orientation orientation) {
        this.type = type;
        this.cells = computeCells(type, origin, orientation);
    }

    private static List<Coordinate> computeCells(ShipType type, Coordinate origin, Orientation o) {
        List<Coordinate> cells = new ArrayList<>();
        for (int i = 0; i < type.size(); i++) {
            int col = origin.col() + (o == Orientation.HORIZONTAL ? i : 0);
            int row = origin.row() + (o == Orientation.VERTICAL ? i : 0);
            cells.add(new Coordinate(col, row));
        }
        return cells;
    }

    public ShipType type() { return type; }

    public List<Coordinate> cells() { return List.copyOf(cells); }

    public boolean occupies(Coordinate c) { return cells.contains(c); }

    public boolean registerHit(Coordinate c) {
        if (!cells.contains(c)) return false;
        hits.add(c);
        return true;
    }

    public boolean isSunk() { return hits.size() == cells.size(); }
}