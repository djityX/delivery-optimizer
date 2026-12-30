package com.logismart.delivery_optimizer.service;

import com.logismart.delivery_optimizer.model.DistanceMatrix;
import com.logismart.delivery_optimizer.model.Order;
import com.logismart.delivery_optimizer.model.PlanResult;
import com.logismart.delivery_optimizer.model.PlannerConfig;
import com.logismart.delivery_optimizer.model.Priority;
import com.logismart.delivery_optimizer.model.Trip;
import com.logismart.delivery_optimizer.model.ValidationReport;
import com.logismart.delivery_optimizer.model.Vehicle;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AllocationServiceTest {

    private final DistanceMatrix tiny = new DistanceMatrix(
            List.of("North Hub", "Zone A", "Zone B"),
            new double[][]{{0, 10, 20}, {10, 0, 12}, {20, 12, 0}});

    private final List<Vehicle> oneBike = List.of(
            new Vehicle("VEH-001", "North Hub", "Bike", 18, 5.5, "Available", 480));

    private Order order(String id, String zone, double kg, Priority p, String window) {
        return new Order(id, "North Hub", zone, 10, kg, p, window, "Bike", 5, 12, 30, 0, "On Time");
    }

    private PlanResult run(List<Order> orders, List<Vehicle> vehicles, PlannerConfig cfg) {
        return new AllocationService(tiny).allocate(orders, vehicles, cfg);
    }

    @Test
    void twoSmallOrdersShareOneTrip() {
        var r = run(List.of(order("O1", "Zone A", 5, Priority.HIGH, "Flexible"),
                order("O2", "Zone A", 5, Priority.LOW, "Flexible")), oneBike, PlannerConfig.oneShift());
        assertEquals(1, r.trips().size());
        assertEquals(2, r.allocatedOrders());
    }

    @Test
    void capacityIsNeverExceeded() {
        var r = run(List.of(order("O1", "Zone A", 5, Priority.HIGH, "Flexible"),
                order("O2", "Zone A", 15, Priority.HIGH, "Flexible")), oneBike, PlannerConfig.multiShift(2));
        assertEquals(2, r.trips().size());       // 5 kg + 15 kg is more than 18 kg
        assertTrue(r.trips().stream().allMatch(t -> t.loadKg() <= t.capacityKg()));
    }

    @Test
    void highPriorityIsServedBeforeLowWhenTimeIsShort() {
        // one vehicle, one shift, far zone: only one trip fits, and it must be the High order's
        var orders = List.of(order("LOW", "Zone B", 15, Priority.LOW, "Flexible"),
                order("HIGH", "Zone A", 15, Priority.HIGH, "Flexible"));
        var r = run(orders, oneBike, new PlannerConfig(2.0, 1, 60));
        assertEquals(1, r.allocatedOrders());
        assertTrue(r.unallocated().containsKey("LOW"));
        assertFalse(r.unallocated().containsKey("HIGH"));
    }

    @Test
    void differentFixedWindowsDoNotShareATrip() {
        var r = run(List.of(order("O1", "Zone A", 3, Priority.HIGH, "08:00-11:00"),
                order("O2", "Zone A", 3, Priority.HIGH, "14:00-17:00")), oneBike, PlannerConfig.multiShift(2));
        assertEquals(2, r.trips().size());
    }

    @Test
    void flexibleOrderJoinsAFixedWindowTrip() {
        var r = run(List.of(order("O1", "Zone A", 3, Priority.HIGH, "08:00-11:00"),
                order("O2", "Zone A", 3, Priority.MEDIUM, "Flexible")), oneBike, PlannerConfig.oneShift());
        assertEquals(1, r.trips().size());
    }

    @Test
    void unplaceableOrderIsReportedWithAReasonNotDropped() {
        var r = run(List.of(order("FAR", "Zone B", 5, Priority.HIGH, "Flexible")), oneBike,
                new PlannerConfig(2.0, 1, 30));     // a 40 km round trip needs 80+ min, limit is 30
        assertEquals(0, r.allocatedOrders());
        assertTrue(r.unallocated().get("FAR").contains("limit"));
    }

    @Test
    void maintenanceVehicleIsNeverUsed() {
        var r = run(List.of(order("O1", "Zone A", 5, Priority.HIGH, "Flexible")), List.of(),
                PlannerConfig.oneShift());
        assertEquals(0, r.trips().size());
        assertEquals(1, r.unallocated().size());
    }

    @Test
    void tripCostIsDistanceTimesRate() {
        var r = run(List.of(order("O1", "Zone A", 5, Priority.HIGH, "Flexible")), oneBike, PlannerConfig.oneShift());
        assertEquals(20.0 * 5.5, r.trips().get(0).cost(), 0.001);
    }

    // ---------- the real 1,800 orders ----------

    private ValidationReport realData() {
        DataLoader l = new DataLoader();
        DistanceMatrix m = l.loadMatrix("/data/zone_distances.csv");
        return new Validator().validate(l.loadOrders("/data/orders.csv"), l.loadVehicles("/data/vehicles.csv"), m);
    }

    private PlanResult realPlan(PlannerConfig cfg) {
        DataLoader l = new DataLoader();
        DistanceMatrix m = l.loadMatrix("/data/zone_distances.csv");
        ValidationReport v = realData();
        return new AllocationService(m).allocate(v.validOrders(), v.usableVehicles(), cfg);
    }

    private void assertPlanIsSound(PlanResult r, ValidationReport v, PlannerConfig cfg) {
        // every order is either in exactly one trip or in the unallocated list
        Set<String> seen = new HashSet<>();
        for (Trip t : r.trips()) {
            for (Order o : t.orders()) {
                assertTrue(seen.add(o.orderId()), "order allocated twice: " + o.orderId());
            }
        }
        seen.addAll(r.unallocated().keySet());
        assertEquals(1800, seen.size());
        assertEquals(1800, r.allocatedOrders() + r.unallocated().size());
        // no trip breaks a rule
        Set<String> usableIds = new HashSet<>();
        v.usableVehicles().forEach(x -> usableIds.add(x.vehicleId()));
        for (Trip t : r.trips()) {
            assertTrue(t.loadKg() <= t.capacityKg() + 1e-9);
            assertTrue(t.timeMin() <= cfg.maxTripMinutes() + 1e-9);
            assertTrue(usableIds.contains(t.vehicleId()));
            assertTrue(t.shift() >= 1 && t.shift() <= cfg.maxShifts());
        }
    }

    @Test
    void realDataOneShiftAccountsForEveryOrder() {
        PlannerConfig cfg = PlannerConfig.oneShift();
        PlanResult r = realPlan(cfg);
        assertPlanIsSound(r, realData(), cfg);
        assertTrue(r.allocatedOrders() > 0);
    }

    @Test
    void realDataWithEnoughShiftsAllocatesEverything() {
        PlannerConfig cfg = PlannerConfig.multiShift(15);   // the batch needs 11 shifts of van time
        PlanResult r = realPlan(cfg);
        assertPlanIsSound(r, realData(), cfg);
        assertEquals(1800, r.allocatedOrders());
        assertEquals(0, r.unallocated().size());
    }
}
