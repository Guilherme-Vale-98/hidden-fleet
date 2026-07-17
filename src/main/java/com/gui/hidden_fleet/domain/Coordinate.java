package com.gui.hidden_fleet.domain;

public record Coordinate(int col, int row) {

    public Coordinate {
        if (col < 0 || col > 9 || row < 0 || row > 9) {
            throw new IllegalArgumentException("Coordinate out of bounds: col=" + col + ", row=" + row);
        }
    }

    public static Coordinate parse(String s) {
        if (s == null || s.length() < 2 || s.length() > 3) {
            throw new IllegalArgumentException("Invalid coordinate: " + s);
        }
        int col = Character.toUpperCase(s.charAt(0)) - 'A';
        int row = Integer.parseInt(s.substring(1)) - 1;
        return new Coordinate(col, row);
    }

    @Override
    public String toString() {
        return "" + (char) ('A' + col) + (row + 1);
    }
}