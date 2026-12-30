package com.logismart.delivery_optimizer.web;

import com.logismart.delivery_optimizer.model.DataSummary;
import com.logismart.delivery_optimizer.model.KpiReport;
import com.logismart.delivery_optimizer.model.TripRow;
import com.logismart.delivery_optimizer.service.PlannerService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The API. Presentation only: all rules live in the service package. */
@RestController
public class PlannerController {

    private final PlannerService planner;

    public PlannerController(PlannerService planner) {
        this.planner = planner;
    }

    /** Data summary and validation result. */
    @GetMapping("/api/summary")
    public DataSummary summary() {
        return planner.summary();
    }

    /** Run the optimizer and return baseline vs optimized KPIs. */
    @PostMapping("/api/optimize")
    public KpiReport optimize(@RequestParam(name = "shifts", defaultValue = "15") int shifts) {
        if (shifts < 1 || shifts > 60) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "shifts must be between 1 and 60");
        }
        return planner.optimize(shifts);
    }

    /** Trips of the last run, optionally for one hub. */
    @GetMapping("/api/trips")
    public List<TripRow> trips(@RequestParam(name = "hub", required = false) String hub,
                               @RequestParam(name = "limit", defaultValue = "200") int limit) {
        return planner.trips(hub, Math.max(1, Math.min(limit, 1000)));
    }

    /** Orders the last run could not place, with reasons (first 200). */
    @GetMapping("/api/unallocated")
    public Map<String, Object> unallocated() {
        Map<String, String> all = planner.unallocated();
        List<Map<String, String>> rows = new ArrayList<>();
        for (Map.Entry<String, String> e : all.entrySet()) {
            if (rows.size() >= 200) {
                break;
            }
            rows.add(Map.of("orderId", e.getKey(), "reason", e.getValue()));
        }
        return Map.of("total", all.size(), "shown", rows.size(), "orders", rows);
    }
}
