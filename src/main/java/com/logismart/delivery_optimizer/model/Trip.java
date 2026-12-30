package com.logismart.delivery_optimizer.model;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** One vehicle run: leaves a hub, visits some zones, returns to the hub. */
public class Trip {
    private final String hub;
    private final String vehicleType;
    private final double capacityKg;
    private final double costPerKm;
    private final List<Order> orders = new ArrayList<>();
    private final Set<String> zones = new LinkedHashSet<>();
    private List<String> route = new ArrayList<>();   // zones in visiting order
    private String window;                            // null until a fixed-window order joins
    private double loadKg;
    private double serviceMin;
    private double distanceKm;
    private double timeMin;
    private int bestPriorityRank = Integer.MAX_VALUE;
    private String vehicleId;
    private int shift;                                // 1 = first shift of the vehicle
    private int tripNo;

    public Trip(String hub, String vehicleType, double capacityKg, double costPerKm) {
        this.hub = hub;
        this.vehicleType = vehicleType;
        this.capacityKg = capacityKg;
        this.costPerKm = costPerKm;
    }

    /** Can this order share the trip as far as delivery windows go? Flexible fits anywhere. */
    public boolean windowCompatible(Order o) {
        return "Flexible".equalsIgnoreCase(o.deliveryWindow()) || window == null
                || window.equals(o.deliveryWindow());
    }

    public void add(Order o, List<String> newRoute, double newDistanceKm, double minutesPerKm) {
        orders.add(o);
        zones.add(o.destinationZone());
        loadKg += o.weightKg();
        serviceMin += o.serviceTimeMin();
        bestPriorityRank = Math.min(bestPriorityRank, o.priority().rank());
        if (!"Flexible".equalsIgnoreCase(o.deliveryWindow())) {
            window = o.deliveryWindow();
        }
        route = new ArrayList<>(newRoute);
        distanceKm = newDistanceKm;
        timeMin = newDistanceKm * minutesPerKm + serviceMin;
    }

    public void assign(String vehicleId, int shift) { this.vehicleId = vehicleId; this.shift = shift; }

    public void setTripNo(int tripNo) { this.tripNo = tripNo; }

    public String hub() { return hub; }
    public String vehicleType() { return vehicleType; }
    public double capacityKg() { return capacityKg; }
    public List<Order> orders() { return orders; }
    public Set<String> zones() { return zones; }
    public List<String> route() { return route; }
    public String window() { return window == null ? "Flexible" : window; }
    public double loadKg() { return loadKg; }
    public double serviceMin() { return serviceMin; }
    public double distanceKm() { return distanceKm; }
    public double timeMin() { return timeMin; }
    public double cost() { return distanceKm * costPerKm; }
    public double utilisation() { return loadKg / capacityKg; }
    public int bestPriorityRank() { return bestPriorityRank; }
    public String vehicleId() { return vehicleId; }
    public int shift() { return shift; }
    public int tripNo() { return tripNo; }
}
