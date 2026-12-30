package com.logismart.delivery_optimizer.model;

import java.util.List;
import java.util.Map;

/**
 * What the planner produced: the trips that got a vehicle, and every order that
 * could not be allocated together with the reason. Nothing is silently dropped.
 */
public record PlanResult(List<Trip> trips, Map<String, String> unallocated, int shiftsUsed) {

    public int allocatedOrders() {
        return trips.stream().mapToInt(t -> t.orders().size()).sum();
    }

    public double totalDistanceKm() {
        return trips.stream().mapToDouble(Trip::distanceKm).sum();
    }

    public double totalCost() {
        return trips.stream().mapToDouble(Trip::cost).sum();
    }
}
