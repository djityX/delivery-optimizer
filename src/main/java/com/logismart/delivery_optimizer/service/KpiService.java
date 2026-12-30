package com.logismart.delivery_optimizer.service;

import com.logismart.delivery_optimizer.model.KpiReport;
import com.logismart.delivery_optimizer.model.Order;
import com.logismart.delivery_optimizer.model.PlanResult;
import com.logismart.delivery_optimizer.model.Trip;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Works out baseline and optimized KPIs with the same definitions on both sides.
 * Baseline cost = planned distance x cost per km of the order's required vehicle type
 * (the data does not say which vehicle was really used, so this is an assumption).
 */
public class KpiService {

    public KpiReport build(List<Order> orders, PlanResult plan, Map<String, Double> ratePerKmByType, int shiftsAllowed) {
        double baseDist = 0, baseCost = 0, delay = 0;
        int onTime = 0;
        for (Order o : orders) {
            baseDist += o.plannedDistanceKm();
            baseCost += o.plannedDistanceKm() * rate(ratePerKmByType, o);
            delay += o.delayMin();
            if ("On Time".equalsIgnoreCase(o.deliveryStatus())) {
                onTime++;
            }
        }

        Set<String> allocatedIds = new HashSet<>();
        double utilSum = 0, tripMinutes = 0;
        for (Trip t : plan.trips()) {
            utilSum += t.utilisation();
            tripMinutes += t.timeMin();
            for (Order o : t.orders()) {
                allocatedIds.add(o.orderId());
            }
        }
        double baseDistAllocated = 0, baseCostAllocated = 0;
        for (Order o : orders) {
            if (allocatedIds.contains(o.orderId())) {
                baseDistAllocated += o.plannedDistanceKm();
                baseCostAllocated += o.plannedDistanceKm() * rate(ratePerKmByType, o);
            }
        }

        int n = orders.size();
        int allocated = plan.allocatedOrders();
        int trips = plan.trips().size();
        double optDist = plan.totalDistanceKm();
        double optCost = plan.totalCost();

        return new KpiReport(
                shiftsAllowed,
                n, r2(baseDist), r2(baseCost), r2(pct(onTime, n)), r2(n == 0 ? 0 : delay / n),
                allocated, plan.unallocated().size(), r2(pct(allocated, n)), trips, plan.shiftsUsed(),
                r2(optDist), r2(optCost), r2(trips == 0 ? 0 : 100.0 * utilSum / trips),
                r2(trips == 0 ? 0 : (double) allocated / trips), r2(tripMinutes),
                r2(baseDistAllocated), r2(baseCostAllocated),
                r2(saving(baseDistAllocated, optDist)), r2(saving(baseCostAllocated, optCost)));
    }

    private double rate(Map<String, Double> rates, Order o) {
        return rates.getOrDefault(o.requiredVehicleType(), 0.0);
    }

    private double pct(double part, double whole) {
        return whole == 0 ? 0 : 100.0 * part / whole;
    }

    /** (baseline - optimized) / baseline, as a percentage. Positive means better. */
    private double saving(double baseline, double optimized) {
        return baseline == 0 ? 0 : 100.0 * (baseline - optimized) / baseline;
    }

    private double r2(double x) {
        return Math.round(x * 100.0) / 100.0;
    }
}
