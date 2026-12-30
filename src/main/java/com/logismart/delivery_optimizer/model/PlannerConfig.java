package com.logismart.delivery_optimizer.model;

/**
 * Settings for the planner.
 * minutesPerKm   - travel speed assumption (the supplied times fit about 1.9 min/km).
 * maxShifts      - how many shifts each vehicle may work (1 = one 480-minute shift).
 * maxTripMinutes - longest a single trip may take (the vehicles' 480-minute working limit).
 */
public record PlannerConfig(double minutesPerKm, int maxShifts, double maxTripMinutes) {

    public static PlannerConfig oneShift() { return new PlannerConfig(2.0, 1, 480); }

    public static PlannerConfig multiShift(int shifts) { return new PlannerConfig(2.0, shifts, 480); }
}
