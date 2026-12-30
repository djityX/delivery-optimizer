package com.logismart.delivery_optimizer.service;

import com.logismart.delivery_optimizer.model.DistanceMatrix;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Orders the zones of one trip: start at the hub, visit every zone, come back.
 * Step 1, nearest neighbour: always drive to the closest zone not yet visited.
 * Step 2, 2-opt: try reversing a stretch of the route and keep it if the trip gets shorter.
 */
public class RouteOptimizer {

    /** A visiting order for the zones and the total round-trip distance. */
    public record Route(List<String> stops, double distanceKm) { }

    private final DistanceMatrix matrix;

    public RouteOptimizer(DistanceMatrix matrix) {
        this.matrix = matrix;
    }

    public Route plan(String hub, Collection<String> zones) {
        Route nn = nearestNeighbour(hub, zones);
        return twoOpt(hub, nn);
    }

    public Route nearestNeighbour(String hub, Collection<String> zones) {
        List<String> left = new ArrayList<>(zones);
        List<String> order = new ArrayList<>();
        String here = hub;
        while (!left.isEmpty()) {
            String closest = left.get(0);
            for (String z : left) {
                if (matrix.distance(here, z) < matrix.distance(here, closest)) {
                    closest = z;
                }
            }
            order.add(closest);
            left.remove(closest);
            here = closest;
        }
        return new Route(order, tourDistance(hub, order));
    }

    public Route twoOpt(String hub, Route start) {
        List<String> best = new ArrayList<>(start.stops());
        double bestDistance = start.distanceKm();
        boolean improved = true;
        while (improved) {
            improved = false;
            for (int i = 0; i < best.size() - 1; i++) {
                for (int j = i + 1; j < best.size(); j++) {
                    List<String> trial = new ArrayList<>(best);
                    java.util.Collections.reverse(trial.subList(i, j + 1));
                    double d = tourDistance(hub, trial);
                    if (d < bestDistance - 1e-9) {
                        best = trial;
                        bestDistance = d;
                        improved = true;
                    }
                }
            }
        }
        return new Route(best, bestDistance);
    }

    /** hub -> stops in order -> hub */
    public double tourDistance(String hub, List<String> stops) {
        if (stops.isEmpty()) {
            return 0;
        }
        double total = matrix.distance(hub, stops.get(0));
        for (int i = 0; i < stops.size() - 1; i++) {
            total += matrix.distance(stops.get(i), stops.get(i + 1));
        }
        return total + matrix.distance(stops.get(stops.size() - 1), hub);
    }
}
