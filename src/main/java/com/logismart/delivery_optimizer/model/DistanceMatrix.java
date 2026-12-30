package com.logismart.delivery_optimizer.model;

import java.util.List;
import java.util.Map;

/**
 * Road distances between every hub and zone.
 * A HashMap turns a name like "Zone B" into a row number (O(1)),
 * and a 2D array holds the distances, so distance(a, b) is a quick lookup.
 */
public class DistanceMatrix {
    private final Map<String, Integer> index;
    private final double[][] km;

    public DistanceMatrix(List<String> names, double[][] km) {
        this.km = km;
        this.index = new java.util.HashMap<>();
        for (int i = 0; i < names.size(); i++) {
            index.put(names.get(i), i);
        }
    }

    public boolean contains(String place) { return index.containsKey(place); }

    public int size() { return km.length; }

    public double distance(String from, String to) {
        Integer i = index.get(from);
        Integer j = index.get(to);
        if (i == null || j == null) {
            throw new IllegalArgumentException("Unknown place: " + (i == null ? from : to));
        }
        return km[i][j];
    }
}
