package com.logismart.delivery_optimizer.service;

import com.logismart.delivery_optimizer.model.DistanceMatrix;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataLoaderTest {

    private final DataLoader loader = new DataLoader();

    @Test
    void loadsAllOrders() {
        assertEquals(1800, loader.loadOrders("/data/orders.csv").size());
    }

    @Test
    void loadsAllVehicles() {
        var vehicles = loader.loadVehicles("/data/vehicles.csv");
        assertEquals(52, vehicles.size());
        assertEquals(47, vehicles.stream().filter(v -> v.isAvailable()).count());
    }

    @Test
    void loadsDistanceMatrix() {
        DistanceMatrix m = loader.loadMatrix("/data/zone_distances.csv");
        assertEquals(12, m.size());
        assertEquals(52.0, m.distance("North Hub", "South Hub"), 0.001);
        assertEquals(m.distance("Zone A", "Zone B"), m.distance("Zone B", "Zone A"), 0.001);
        assertTrue(m.contains("Zone H"));
    }
}
