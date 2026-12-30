package com.logismart.delivery_optimizer.service;

import com.logismart.delivery_optimizer.model.DistanceMatrix;
import com.logismart.delivery_optimizer.model.Order;
import com.logismart.delivery_optimizer.model.ValidationReport;
import com.logismart.delivery_optimizer.model.Vehicle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Checks the data before any optimization.
 * A bad order is rejected with a reason, and the good orders carry on:
 * one bad row must never throw away the other 1,799.
 */
public class Validator {

    public ValidationReport validate(List<Order> orders, List<Vehicle> vehicles, DistanceMatrix matrix) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        // ---- vehicle side ----
        List<Vehicle> usable = new ArrayList<>();
        Set<String> seenVehicleIds = new HashSet<>();
        Map<String, Double> maxCapacityByType = new HashMap<>();   // largest capacity per vehicle type
        for (Vehicle v : vehicles) {
            if (v.vehicleId() == null || v.vehicleId().isBlank() || !seenVehicleIds.add(v.vehicleId())) {
                warnings.add("Vehicle " + v.vehicleId() + ": missing or duplicate Vehicle_ID, excluded.");
                continue;
            }
            if (v.capacityKg() <= 0 || v.costPerKm() <= 0 || v.maxWorkingMinutes() <= 0) {
                warnings.add(v.vehicleId() + ": capacity, cost or working minutes is not positive, excluded.");
                continue;
            }
            if (!matrix.contains(v.hub())) {
                warnings.add(v.vehicleId() + ": hub '" + v.hub() + "' is not in the distance matrix, excluded.");
                continue;
            }
            if (!v.isAvailable()) {
                warnings.add(v.vehicleId() + " (" + v.hub() + " " + v.vehicleType()
                        + ") is in " + v.availability() + " and is excluded from assignment.");
                continue;
            }
            usable.add(v);
            maxCapacityByType.merge(v.vehicleType(), v.capacityKg(), Math::max);
        }

        // ---- order side ----
        List<Order> valid = new ArrayList<>();
        Set<String> seenOrderIds = new HashSet<>();
        for (Order o : orders) {
            String reason = checkOrder(o, seenOrderIds, matrix, maxCapacityByType);
            if (reason == null) {
                valid.add(o);
            } else {
                errors.add(o.orderId() + ": " + reason);
            }
        }
        return new ValidationReport(valid, errors, warnings, usable);
    }

    /** Returns the reason an order is invalid, or null when it is fine. */
    private String checkOrder(Order o, Set<String> seenIds, DistanceMatrix matrix,
                              Map<String, Double> maxCapacityByType) {
        if (o.orderId() == null || o.orderId().isBlank()) {
            return "missing Order_ID";
        }
        if (!seenIds.add(o.orderId())) {
            return "duplicate Order_ID";
        }
        if (!matrix.contains(o.originHub())) {
            return "unknown origin hub '" + o.originHub() + "'";
        }
        if (!matrix.contains(o.destinationZone())) {
            return "unknown destination zone '" + o.destinationZone() + "'";
        }
        if (o.weightKg() <= 0) {
            return "weight must be above 0";
        }
        if (o.distanceKm() <= 0 || o.plannedDistanceKm() <= 0) {
            return "distance must be above 0";
        }
        if (o.serviceTimeMin() < 0) {
            return "service time is negative";
        }
        Double capacity = maxCapacityByType.get(o.requiredVehicleType());
        if (capacity == null) {
            return "no available vehicle of type '" + o.requiredVehicleType() + "'";
        }
        if (o.weightKg() > capacity) {
            return "weight " + o.weightKg() + " kg is more than the largest "
                    + o.requiredVehicleType() + " capacity (" + capacity + " kg)";
        }
        return null;
    }
}
