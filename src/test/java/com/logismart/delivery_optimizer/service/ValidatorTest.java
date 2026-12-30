package com.logismart.delivery_optimizer.service;

import com.logismart.delivery_optimizer.model.DistanceMatrix;
import com.logismart.delivery_optimizer.model.Order;
import com.logismart.delivery_optimizer.model.Priority;
import com.logismart.delivery_optimizer.model.ValidationReport;
import com.logismart.delivery_optimizer.model.Vehicle;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidatorTest {

    private final Validator validator = new Validator();

    private final DistanceMatrix matrix = new DistanceMatrix(
            List.of("North Hub", "Zone A"),
            new double[][]{{0, 10}, {10, 0}});

    private final List<Vehicle> bike = List.of(
            new Vehicle("VEH-001", "North Hub", "Bike", 18, 5.5, "Available", 480));

    private Order order(String id, String zone, double weight) {
        return new Order(id, "North Hub", zone, 10, weight, Priority.HIGH,
                "Flexible", "Bike", 5, 12, 30, 0, "On Time");
    }

    @Test
    void goodOrderIsAccepted() {
        ValidationReport r = validator.validate(List.of(order("ORD-1", "Zone A", 5)), bike, matrix);
        assertEquals(1, r.validOrders().size());
        assertEquals(0, r.errorCount());
    }

    @Test
    void rejectsDuplicateUnknownZoneAndOverweight() {
        List<Order> orders = List.of(
                order("ORD-1", "Zone A", 5),
                order("ORD-1", "Zone A", 5),      // duplicate id
                order("ORD-2", "Zone Z", 5),      // zone not in the matrix
                order("ORD-3", "Zone A", 999));   // heavier than any bike
        ValidationReport r = validator.validate(orders, bike, matrix);
        assertEquals(1, r.validOrders().size());   // the good rows still get through
        assertEquals(3, r.errorCount());
    }

    @Test
    void rejectsZeroWeight() {
        ValidationReport r = validator.validate(List.of(order("ORD-1", "Zone A", 0)), bike, matrix);
        assertEquals(0, r.validOrders().size());
        assertTrue(r.errors().get(0).contains("weight"));
    }

    @Test
    void maintenanceVehicleIsExcludedWithWarning() {
        List<Vehicle> vehicles = List.of(
                new Vehicle("VEH-001", "North Hub", "Bike", 18, 5.5, "Available", 480),
                new Vehicle("VEH-002", "North Hub", "Bike", 18, 5.5, "Maintenance", 480));
        ValidationReport r = validator.validate(List.of(), vehicles, matrix);
        assertEquals(1, r.usableVehicles().size());
        assertEquals(1, r.warningCount());
    }

    @Test
    void realDataPassesWithFiveMaintenanceWarnings() {
        DataLoader loader = new DataLoader();
        ValidationReport r = validator.validate(
                loader.loadOrders("/data/orders.csv"),
                loader.loadVehicles("/data/vehicles.csv"),
                loader.loadMatrix("/data/zone_distances.csv"));
        assertEquals(1800, r.validOrders().size());
        assertEquals(0, r.errorCount());
        assertEquals(5, r.warningCount());
        assertEquals(47, r.usableVehicles().size());
    }
}
