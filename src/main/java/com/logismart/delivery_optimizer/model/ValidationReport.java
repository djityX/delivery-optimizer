package com.logismart.delivery_optimizer.model;

import java.util.List;

/**
 * Result of the data checks.
 * validOrders go on to the optimizer; errors explain every rejected order;
 * warnings are things to know about (such as vehicles in maintenance) that do not stop the run.
 */
public record ValidationReport(
        List<Order> validOrders,
        List<String> errors,
        List<String> warnings,
        List<Vehicle> usableVehicles) {

    public int errorCount() { return errors.size(); }

    public int warningCount() { return warnings.size(); }
}
