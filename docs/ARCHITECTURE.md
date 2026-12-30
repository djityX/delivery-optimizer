# Cloud-native design - Smart Delivery Route and Resource Optimization

## What is built today
One Spring Boot application with clear layers. Each layer only talks to the one below it.

| Layer | Classes | Job |
|---|---|---|
| Web page | `static/index.html` | Shows data summary, a Run button, KPI comparison and the trips table |
| API | `web/PlannerController` | Four HTTP endpoints. No business rules. |
| Application service | `service/PlannerService` | Loads data once, runs validation, allocation and KPIs |
| Logic | `Validator`, `AllocationService`, `RouteOptimizer`, `KpiService` | All rules and algorithms. Know nothing about HTTP. |
| Data | `DataLoader` + CSV files in `resources/data` | Orders, vehicles and the distance matrix |

## API
| Method and path | Purpose |
|---|---|
| GET `/api/summary` | Counts, validation result, orders by hub, priority and vehicle type |
| POST `/api/optimize?shifts=N` | Runs the planner, returns baseline vs optimized KPIs |
| GET `/api/trips?hub=&limit=` | Trips of the last run |
| GET `/api/unallocated` | Orders that could not be planned, with the reason |

## Container
A two-stage `Dockerfile`: stage 1 builds the jar with the Maven wrapper, stage 2 copies only the jar
onto a Java runtime image. `docker-compose.yml` runs it on port 8080.

## How it would split in the cloud
- Web page: static hosting or a small nginx container.
- API: a stateless container behind a load balancer.
- Optimizer: its own container, because it uses the CPU heavily, so it can be limited and scaled separately.
- Data: a database or object storage instead of CSV files.

## Configuration and scale concerns
1. **Configuration from the environment.** The port can already be set with `SERVER_PORT`. The speed
   assumption (2 min per km), the number of shifts and the 480-minute trip limit are in `PlannerConfig`
   and the web request. Moving them to environment variables is the next change before real use.
2. **The plan is kept in memory.** `PlannerService` holds the last result, so a restart loses it and two
   copies of the app would not share it. A real deployment needs shared storage for the plan.
3. **CSV files inside the jar** are fine for a prototype. At larger sizes they should move to a database.

## Not done
The Docker files are written but this prototype has not been deployed to any cloud service.
