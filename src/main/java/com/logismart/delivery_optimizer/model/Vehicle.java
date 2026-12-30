package com.logismart.delivery_optimizer.model;

/** One vehicle, exactly as it appears in vehicles.csv. */
public record Vehicle(
        String vehicleId,
        String hub,
        String vehicleType,
        double capacityKg,
        double costPerKm,
        String availability,
        int maxWorkingMinutes) {

    public boolean isAvailable() {
        return "Available".equalsIgnoreCase(availability);
    }
}
