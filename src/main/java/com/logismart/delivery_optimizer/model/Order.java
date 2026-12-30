package com.logismart.delivery_optimizer.model;

/** One delivery order, exactly as it appears in orders.csv. */
public record Order(
        String orderId,
        String originHub,
        String destinationZone,
        double distanceKm,
        double weightKg,
        Priority priority,
        String deliveryWindow,
        String requiredVehicleType,
        double serviceTimeMin,
        double plannedDistanceKm,
        double estimatedTimeMin,
        double delayMin,
        String deliveryStatus) {
}
