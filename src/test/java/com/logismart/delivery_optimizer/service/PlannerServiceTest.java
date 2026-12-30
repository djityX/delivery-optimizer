package com.logismart.delivery_optimizer.service;

import com.logismart.delivery_optimizer.model.DataSummary;
import com.logismart.delivery_optimizer.model.KpiReport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs the whole chain on the real data, without starting the web server. */
class PlannerServiceTest {

    @Test
    void summaryMatchesTheSuppliedData() {
        DataSummary s = new PlannerService().summary();
        assertEquals(1800, s.orders());
        assertEquals(1800, s.validOrders());
        assertEquals(52, s.vehicles());
        assertEquals(47, s.availableVehicles());
        assertEquals(1800, s.ordersByHub().values().stream().mapToInt(Integer::intValue).sum());
    }

    @Test
    void baselineMatchesTheSuppliedPlan() {
        KpiReport k = new PlannerService().optimize(15);
        assertEquals(77598.98, k.baselineDistanceKm(), 0.01);
        assertEquals(67.89, k.baselineOnTimeRatePct(), 0.01);
        assertEquals(8.76, k.baselineAvgDelayMin(), 0.01);
    }

    @Test
    void fullBatchPlansEveryOrderAndSavesDistance() {
        PlannerService service = new PlannerService();
        KpiReport k = service.optimize(15);
        assertEquals(1800, k.allocatedOrders());
        assertEquals(0, k.unallocatedOrders());
        assertTrue(k.optimizedDistanceKm() < k.baselineDistanceKm());
        assertTrue(k.meanUtilisationPct() <= 100.0);
        assertEquals(k.baselineDistanceKm(), k.baselineDistanceForAllocatedKm(), 0.01);
        assertTrue(service.trips("North Hub", 1000).stream().allMatch(t -> t.hub().equals("North Hub")));
    }

    @Test
    void oneShiftLeavesOrdersUnallocatedWithReasons() {
        PlannerService service = new PlannerService();
        KpiReport k = service.optimize(1);
        assertTrue(k.unallocatedOrders() > 0);
        assertEquals(1800, k.allocatedOrders() + k.unallocatedOrders());
        assertEquals(k.unallocatedOrders(), service.unallocated().size());
        assertTrue(service.unallocated().values().stream().allMatch(r -> !r.isBlank()));
    }
}
