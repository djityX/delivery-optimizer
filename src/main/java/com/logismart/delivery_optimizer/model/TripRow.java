package com.logismart.delivery_optimizer.model;

/** One line of the trips table. */
public record TripRow(
        int tripNo, String hub, String vehicleId, String vehicleType, int shift, String window,
        int orders, double loadKg, double utilisationPct, String route,
        double distanceKm, double timeMin, double cost) {
}
