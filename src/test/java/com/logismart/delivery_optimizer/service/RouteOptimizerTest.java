package com.logismart.delivery_optimizer.service;

import com.logismart.delivery_optimizer.model.DistanceMatrix;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Hand-checkable test. Hub A with zones B, C, D and these distances (km):
 * A-B 4, A-C 10, A-D 6, B-C 5, B-D 3, C-D 7.
 *   Nearest neighbour: A -> B (4) -> D (3) -> C (7) -> A (10) = 24 km
 *   After 2-opt:       A -> B (4) -> C (5) -> D (7) -> A (6)  = 22 km
 *   22 km is also the best of all 6 possible orders (checked by hand).
 */
class RouteOptimizerTest {

    private final DistanceMatrix matrix = new DistanceMatrix(
            List.of("A", "B", "C", "D"),
            new double[][]{
                    {0, 4, 10, 6},
                    {4, 0, 5, 3},
                    {10, 5, 0, 7},
                    {6, 3, 7, 0}});

    private final RouteOptimizer optimizer = new RouteOptimizer(matrix);

    @Test
    void nearestNeighbourGives24() {
        var route = optimizer.nearestNeighbour("A", List.of("B", "C", "D"));
        assertEquals(List.of("B", "D", "C"), route.stops());
        assertEquals(24.0, route.distanceKm(), 0.001);
    }

    @Test
    void twoOptImprovesTo22() {
        var route = optimizer.plan("A", List.of("B", "C", "D"));
        assertEquals(22.0, route.distanceKm(), 0.001);
        assertEquals(List.of("B", "C", "D"), route.stops());
    }

    @Test
    void singleZoneIsOutAndBack() {
        assertEquals(8.0, optimizer.plan("A", List.of("B")).distanceKm(), 0.001);
    }
}
