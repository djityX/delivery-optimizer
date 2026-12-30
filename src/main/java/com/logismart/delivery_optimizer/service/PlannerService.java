package com.logismart.delivery_optimizer.service;

import com.logismart.delivery_optimizer.model.DataSummary;
import com.logismart.delivery_optimizer.model.DistanceMatrix;
import com.logismart.delivery_optimizer.model.KpiReport;
import com.logismart.delivery_optimizer.model.Order;
import com.logismart.delivery_optimizer.model.PlanResult;
import com.logismart.delivery_optimizer.model.PlannerConfig;
import com.logismart.delivery_optimizer.model.Trip;
import com.logismart.delivery_optimizer.model.TripRow;
import com.logismart.delivery_optimizer.model.ValidationReport;
import com.logismart.delivery_optimizer.model.Vehicle;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Ties the pieces together: load -> validate -> allocate -> KPIs.
 * Data is read and checked once at start-up; the plan is rebuilt each time the user runs it.
 * The web layer talks only to this class.
 */
@Service
public class PlannerService {

    private final List<Order> allOrders;
    private final List<Vehicle> allVehicles;
    private final DistanceMatrix matrix;
    private final ValidationReport validation;
    private final Map<String, Double> rateByType = new HashMap<>();

    private PlanResult lastPlan;      // result of the most recent run, or null before the first run

    public PlannerService() {
        DataLoader loader = new DataLoader();
        this.allOrders = loader.loadOrders("/data/orders.csv");
        this.allVehicles = loader.loadVehicles("/data/vehicles.csv");
        this.matrix = loader.loadMatrix("/data/zone_distances.csv");
        this.validation = new Validator().validate(allOrders, allVehicles, matrix);
        for (Vehicle v : validation.usableVehicles()) {
            rateByType.put(v.vehicleType(), v.costPerKm());
        }
    }

    public DataSummary summary() {
        Map<String, Integer> byHub = new TreeMap<>();
        Map<String, Integer> byPriority = new TreeMap<>();
        Map<String, Integer> byType = new TreeMap<>();
        for (Order o : validation.validOrders()) {
            byHub.merge(o.originHub(), 1, Integer::sum);
            byPriority.merge(o.priority().name(), 1, Integer::sum);
            byType.merge(o.requiredVehicleType(), 1, Integer::sum);
        }
        List<String> firstErrors = validation.errors().subList(0, Math.min(20, validation.errors().size()));
        return new DataSummary(allOrders.size(), validation.validOrders().size(), validation.errorCount(),
                new ArrayList<>(firstErrors), validation.warnings(), allVehicles.size(),
                validation.usableVehicles().size(), matrix.size(), byHub, byPriority, byType);
    }

    public synchronized KpiReport optimize(int shifts) {
        PlannerConfig config = PlannerConfig.multiShift(shifts);
        lastPlan = new AllocationService(matrix).allocate(validation.validOrders(), validation.usableVehicles(), config);
        return new KpiService().build(validation.validOrders(), lastPlan, rateByType, shifts);
    }

    /** Trips of the last run, optionally for one hub; empty before the first run. */
    public synchronized List<TripRow> trips(String hub, int limit) {
        List<TripRow> rows = new ArrayList<>();
        if (lastPlan == null) {
            return rows;
        }
        for (Trip t : lastPlan.trips()) {
            if (hub != null && !hub.isBlank() && !t.hub().equals(hub)) {
                continue;
            }
            if (rows.size() >= limit) {
                break;
            }
            rows.add(new TripRow(t.tripNo(), t.hub(), t.vehicleId(), t.vehicleType(), t.shift(), t.window(),
                    t.orders().size(), round2(t.loadKg()), round2(100.0 * t.utilisation()),
                    String.join(" > ", t.route()), round2(t.distanceKm()), round2(t.timeMin()), round2(t.cost())));
        }
        return rows;
    }

    /** Orders the last run could not allocate, with the reason (order id -> reason). */
    public synchronized Map<String, String> unallocated() {
        return lastPlan == null ? Map.of() : new java.util.LinkedHashMap<>(lastPlan.unallocated());
    }

    public synchronized boolean hasRun() {
        return lastPlan != null;
    }

    private double round2(double x) {
        return Math.round(x * 100.0) / 100.0;
    }
}
