package com.logismart.delivery_optimizer.service;

import com.logismart.delivery_optimizer.model.DistanceMatrix;
import com.logismart.delivery_optimizer.model.KpiReport;
import com.logismart.delivery_optimizer.model.Order;
import com.logismart.delivery_optimizer.model.PlanResult;
import com.logismart.delivery_optimizer.model.PlannerConfig;
import com.logismart.delivery_optimizer.model.Priority;
import com.logismart.delivery_optimizer.model.Vehicle;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KpiServiceTest {

    private final DistanceMatrix matrix = new DistanceMatrix(
            List.of("North Hub", "Zone A"), new double[][]{{0, 10}, {10, 0}});
    private final List<Vehicle> bike = List.of(
            new Vehicle("VEH-001", "North Hub", "Bike", 18, 5.5, "Available", 480));

    private Order order(String id, double kg, String status, double delay) {
        // planned distance 12 km each
        return new Order(id, "North Hub", "Zone A", 10, kg, Priority.HIGH, "Flexible", "Bike", 5, 12, 30, delay, status);
    }

    @Test
    void handCheckedKpis() {
        // two 5 kg orders to Zone A share one trip: 10 km out + 10 km back = 20 km
        List<Order> orders = List.of(order("O1", 5, "On Time", 0), order("O2", 5, "Delayed", 30));
        PlanResult plan = new AllocationService(matrix).allocate(orders, bike, PlannerConfig.oneShift());
        KpiReport k = new KpiService().build(orders, plan, Map.of("Bike", 5.5), 1);

        assertEquals(2, k.orders());
        assertEquals(24.0, k.baselineDistanceKm(), 0.001);        // 12 + 12
        assertEquals(132.0, k.baselineCost(), 0.001);              // 24 km x 5.5
        assertEquals(50.0, k.baselineOnTimeRatePct(), 0.001);      // 1 of 2
        assertEquals(15.0, k.baselineAvgDelayMin(), 0.001);        // (0 + 30) / 2
        assertEquals(1, k.trips());
        assertEquals(100.0, k.allocationRatePct(), 0.001);
        assertEquals(20.0, k.optimizedDistanceKm(), 0.001);
        assertEquals(110.0, k.optimizedCost(), 0.001);             // 20 km x 5.5
        assertEquals(55.56, k.meanUtilisationPct(), 0.01);         // 10 kg of 18 kg
        assertEquals(16.67, k.distanceSavingPct(), 0.01);          // (24 - 20) / 24
        assertEquals(16.67, k.costSavingPct(), 0.01);
    }

    @Test
    void comparisonUsesOnlyAllocatedOrders() {
        // a second shift is not allowed and the vehicle has no time left for the second trip
        List<Order> orders = List.of(order("O1", 15, "On Time", 0), order("O2", 15, "On Time", 0));
        PlanResult plan = new AllocationService(matrix).allocate(orders, bike, new PlannerConfig(2.0, 1, 480));
        KpiReport k = new KpiService().build(orders, plan, Map.of("Bike", 5.5), 1);
        assertEquals(2, k.trips() + k.unallocatedOrders());        // one trip placed and one order left out, or two trips
        assertEquals(12.0 * k.allocatedOrders(), k.baselineDistanceForAllocatedKm(), 0.001);
    }
}
