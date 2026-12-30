package com.logismart.delivery_optimizer.model;

/**
 * Baseline vs optimized numbers.
 * The "ForAllocated" figures compare like with like: the baseline distance and cost of
 * only the orders the optimizer actually planned. Savings use (baseline - optimized) / baseline.
 * Delay and on-time rate are baseline-only: the data has no departure times, so no
 * optimized on-time figure is claimed.
 */
public record KpiReport(
        int shiftsAllowed,
        // ---- baseline (supplied plan, all valid orders) ----
        int orders,
        double baselineDistanceKm,
        double baselineCost,
        double baselineOnTimeRatePct,
        double baselineAvgDelayMin,
        // ---- optimized plan ----
        int allocatedOrders,
        int unallocatedOrders,
        double allocationRatePct,
        int trips,
        int shiftsUsed,
        double optimizedDistanceKm,
        double optimizedCost,
        double meanUtilisationPct,
        double avgOrdersPerTrip,
        double totalTripMinutes,
        // ---- like-for-like comparison (allocated orders only) ----
        double baselineDistanceForAllocatedKm,
        double baselineCostForAllocated,
        double distanceSavingPct,
        double costSavingPct) {
}
