package com.logismart.delivery_optimizer.service;

import com.logismart.delivery_optimizer.model.DistanceMatrix;
import com.logismart.delivery_optimizer.model.Order;
import com.logismart.delivery_optimizer.model.PlanResult;
import com.logismart.delivery_optimizer.model.PlannerConfig;
import com.logismart.delivery_optimizer.model.Trip;
import com.logismart.delivery_optimizer.model.Vehicle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Turns valid orders into trips and gives every trip a vehicle.
 *
 * Phase 1 - build trips. Orders leave a PriorityQueue most urgent first (High, then earliest
 *           window, then heavier first). Each order joins the open trip at its hub, of its
 *           required vehicle type, with a compatible window, that grows the route the least.
 *           If no trip can take it, a new trip is opened.
 * Phase 2 - assign vehicles. Trips are ordered by urgency and placed on a vehicle at the same
 *           hub and type that still has working minutes left in some shift.
 * Anything that cannot be placed is reported as unallocated, with a reason.
 */
public class AllocationService {

    private final DistanceMatrix matrix;
    private final RouteOptimizer router;

    public AllocationService(DistanceMatrix matrix) {
        this.matrix = matrix;
        this.router = new RouteOptimizer(matrix);
    }

    public PlanResult allocate(List<Order> validOrders, List<Vehicle> usableVehicles, PlannerConfig config) {
        Map<String, Double> capacityByType = new HashMap<>();
        Map<String, Double> costByType = new HashMap<>();
        for (Vehicle v : usableVehicles) {
            capacityByType.put(v.vehicleType(), v.capacityKg());
            costByType.put(v.vehicleType(), v.costPerKm());
        }

        Map<String, String> unallocated = new LinkedHashMap<>();
        List<Trip> allTrips = buildTrips(validOrders, capacityByType, costByType, config, unallocated);
        List<Trip> placed = assignVehicles(allTrips, usableVehicles, config, unallocated);

        int tripNo = 1;
        int shiftsUsed = 0;
        for (Trip t : placed) {
            t.setTripNo(tripNo++);
            shiftsUsed = Math.max(shiftsUsed, t.shift());
        }
        return new PlanResult(placed, unallocated, shiftsUsed);
    }

    // ---------------- phase 1 ----------------

    private List<Trip> buildTrips(List<Order> orders, Map<String, Double> capacityByType,
                                  Map<String, Double> costByType, PlannerConfig config,
                                  Map<String, String> unallocated) {
        PriorityQueue<Order> queue = new PriorityQueue<>(urgency());
        queue.addAll(orders);

        Map<String, List<Trip>> openTrips = new HashMap<>();   // key = hub|vehicle type
        List<Trip> all = new ArrayList<>();

        while (!queue.isEmpty()) {
            Order o = queue.poll();
            Double capacity = capacityByType.get(o.requiredVehicleType());
            if (capacity == null) {
                unallocated.put(o.orderId(), "No available vehicle of type " + o.requiredVehicleType());
                continue;
            }
            String key = o.originHub() + "|" + o.requiredVehicleType();
            List<Trip> candidates = openTrips.computeIfAbsent(key, k -> new ArrayList<>());

            Trip bestTrip = null;
            RouteOptimizer.Route bestRoute = null;
            double bestAdded = Double.MAX_VALUE;
            for (Trip t : candidates) {
                if (!t.windowCompatible(o) || t.loadKg() + o.weightKg() > t.capacityKg()) {
                    continue;
                }
                Set<String> zones = new LinkedHashSet<>(t.zones());
                zones.add(o.destinationZone());
                RouteOptimizer.Route r = zones.size() == t.zones().size()
                        ? new RouteOptimizer.Route(t.route(), t.distanceKm())    // same zone: route unchanged
                        : router.plan(o.originHub(), zones);
                double time = r.distanceKm() * config.minutesPerKm() + t.serviceMin() + o.serviceTimeMin();
                if (time > config.maxTripMinutes()) {
                    continue;
                }
                double added = r.distanceKm() - t.distanceKm();
                boolean better = added < bestAdded - 1e-9
                        || (Math.abs(added - bestAdded) <= 1e-9 && bestTrip != null && t.loadKg() > bestTrip.loadKg());
                if (better) {
                    bestTrip = t;
                    bestRoute = r;
                    bestAdded = added;
                }
            }

            if (bestTrip != null) {
                bestTrip.add(o, bestRoute.stops(), bestRoute.distanceKm(), config.minutesPerKm());
                continue;
            }
            // no open trip fits: start a new one
            Trip fresh = new Trip(o.originHub(), o.requiredVehicleType(), capacity,
                    costByType.get(o.requiredVehicleType()));
            RouteOptimizer.Route r = router.plan(o.originHub(), List.of(o.destinationZone()));
            double time = r.distanceKm() * config.minutesPerKm() + o.serviceTimeMin();
            if (time > config.maxTripMinutes()) {
                unallocated.put(o.orderId(), "A trip for this order alone needs " + Math.round(time)
                        + " min, more than the " + Math.round(config.maxTripMinutes()) + "-minute limit");
                continue;
            }
            fresh.add(o, r.stops(), r.distanceKm(), config.minutesPerKm());
            candidates.add(fresh);
            all.add(fresh);
        }
        return all;
    }

    /** Most urgent first: priority, then earliest window (Flexible last), then heavier, then id. */
    private Comparator<Order> urgency() {
        return Comparator
                .comparingInt((Order o) -> o.priority().rank())
                .thenComparing(o -> "Flexible".equalsIgnoreCase(o.deliveryWindow()) ? "99" : o.deliveryWindow())
                .thenComparing(Comparator.comparingDouble(Order::weightKg).reversed())
                .thenComparing(Order::orderId);
    }

    // ---------------- phase 2 ----------------

    private List<Trip> assignVehicles(List<Trip> trips, List<Vehicle> vehicles, PlannerConfig config,
                                      Map<String, String> unallocated) {
        // minutes used by each vehicle in each shift
        Map<String, double[]> used = new HashMap<>();
        for (Vehicle v : vehicles) {
            used.put(v.vehicleId(), new double[config.maxShifts()]);
        }
        List<Trip> ordered = new ArrayList<>(trips);
        ordered.sort(Comparator.comparingInt(Trip::bestPriorityRank)
                .thenComparing(Comparator.comparingDouble(Trip::timeMin).reversed()));

        List<Trip> placed = new ArrayList<>();
        for (Trip t : ordered) {
            Vehicle chosen = null;
            int chosenShift = -1;
            for (int s = 0; s < config.maxShifts() && chosen == null; s++) {
                double fullest = -1;
                for (Vehicle v : vehicles) {
                    if (!v.hub().equals(t.hub()) || !v.vehicleType().equals(t.vehicleType())) {
                        continue;
                    }
                    double already = used.get(v.vehicleId())[s];
                    if (already + t.timeMin() <= v.maxWorkingMinutes() && already > fullest) {
                        fullest = already;           // best fit: the fullest vehicle that still fits
                        chosen = v;
                        chosenShift = s;
                    }
                }
            }
            if (chosen == null) {
                for (Order o : t.orders()) {
                    unallocated.put(o.orderId(), "No " + t.vehicleType() + " time left at " + t.hub()
                            + " within " + config.maxShifts() + " shift(s)");
                }
                continue;
            }
            used.get(chosen.vehicleId())[chosenShift] += t.timeMin();
            t.assign(chosen.vehicleId(), chosenShift + 1);
            placed.add(t);
        }
        return placed;
    }
}
