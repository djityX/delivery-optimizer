package com.logismart.delivery_optimizer.model;

import java.util.List;
import java.util.Map;

/** What the data screen shows: counts, validation outcome and simple breakdowns. */
public record DataSummary(
        int orders,
        int validOrders,
        int errorCount,
        List<String> errors,          // first few only
        List<String> warnings,
        int vehicles,
        int availableVehicles,
        int places,
        Map<String, Integer> ordersByHub,
        Map<String, Integer> ordersByPriority,
        Map<String, Integer> ordersByVehicleType) {
}
