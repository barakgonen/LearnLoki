# Docker Logging Demo — Loki - Promtail - Grafana

## Architecture

```
[service-a]  ─┐
[service-b]  ─┤
[service-c]  ─┼──(stdout/stderr logs)──► [Docker Engine / log files]
[service-d]  ─┤                              │
[service-e]  ─┘                              ▼
                                      [Promtail]
                                           │
                                           ▼
                                      [Loki :3100]
                                           │
                                           ▼
                                   [Grafana :3000]  ◄── you
```

Each Java service emits JSON log lines to stdout every second.
Docker stores the container logs, and Promtail scrapes them from the Docker environment.
Promtail attaches labels such as the container name or service name and pushes the logs to Loki.
Grafana lets you search, filter, and visualize everything.

---

## Quick Start

### 1 — Build and start everything
```bash
docker-compose up --build
```
First run may take a few minutes because Maven dependencies are downloaded and Grafana/Loki need a moment to initialize.

### 2 — Wait for all services to be healthy
```bash
docker-compose ps          # all should show "healthy" or "running"
```

### You should see the infrastructure containers running, and the demo services continuously producing logs.

## View Logs in Grafana

### Step 1 — Open Grafana
Navigate to **http://localhost:3000**

If login is enabled, use the credentials defined in your docker-compose.yml or Grafana environment.

### Step 2 — Add Loki as a data source
1. Go to **Connections** → **Data sources** 
2. Click **Add Data source**
3. Select **Loki**
4. Set the URL to: http://loki:3100

### Step 3 — Explore logs
1. Go to **Explore**
2. Select the **Loki** data source
3. Run a basic query such as:
```logql
{job="docker"}
```
You should see log entries streaming in from all services.


### Step 4 — Filter by service
If Promtail labels logs by container or compose service, you can query specific services.

Example by service/container label:

```logql
{job="docker", container="service-a"}
```

Or search for a word inside the log message:
```logql
{job="docker", container="service-a"}
```

If your label is named differently, such as compose_service, use:
```logql
{job="docker", compose_service="service-c"} |= "panda"
```
### Step 5 — Build a dashboard (optional)
1. Go to **Dashboard → New dashboard**
2. Add a new **Visualization**
3. Choose the **Loki** data source:
4. Try queries like:

#### Count logs over time for one service:
```logql
{job="docker", compose_service="service-c"} |= "panda"
```

#### Count logs over time grouped by service:
```logql
sum by (container) (count_over_time({job="docker"}[1m]))
``` 
This gives you log volume per service over time 

---

## Useful Commands

```bash
# Follow logs of a specific service
docker-compose logs -f service-a

# Check Promtail logs
docker-compose logs -f promtail

# Check Loki readiness
curl http://localhost:3100/ready

# Query Loki labels
curl http://localhost:3100/loki/api/v1/labels

# Query a few recent log streams
curl -G -s "http://localhost:3100/loki/api/v1/query" \
  --data-urlencode 'query={job="docker"}'

# Stop everything and remove volumes (clean slate)
docker-compose down -v
```

---

## Key Files

| File                                                    | Purpose |
|---------------------------------------------------------|---|
| `log-reporter/src/main/java/com/example/logs/Main.java` | Java app — logs a random sentence every 1s |
| `log-reporter/src/main/resources/logback.xml`           | Formats logs as JSON |
| `log-reporter/pom.xml`                                  | Maven build (SLF4J + Logback + JSON encoder) |
| `log-reporter/Dockerfile`                               | Multi-stage build → lean JRE image |
| `log-reporter/promtail/promtail-config.yaml`            | Scrapes Docker/container logs and ships them to Loki |
| `log-reporter/loki/loki-config.yaml`                    | Loki configuration |
| `docker-compose.yml`                                    | Wires services a-e + Fluentd + Elasticsearch + Kibana |

---

## How the Loki Pipeline Works

In this setup, each application writes logs to stdout/stderr.

Docker captures these logs automatically.
Promtail reads them from the Docker/container log source, applies labels, and forwards them to Loki.

A typical Promtail pipeline looks like this:

```yaml
scrape_configs:
   - job_name: docker
     static_configs:
        - targets:
             - localhost
          labels:
             job: docker
             __path__: /var/lib/docker/containers/*/*-json.log
```

Promtail can also parse JSON fields and extract useful labels such as:

* container name
* compose service
* log level
* app name

Unlike Fluentd in the EFK stack, Promtail is focused specifically on log shipping into Loki.

## Why Loki?
**Loki** is designed for log aggregation with lower operational overhead than Elasticsearch-based stacks.

Main advantages:

* No full-text indexing of every field by default
* Stores logs efficiently
* Uses labels for fast filtering
* Integrates naturally with Grafana
* Simpler stack for container log exploration

This makes it especially useful for:

* local development environments
* Docker Compose setups
* lightweight centralized logging
* service-oriented systems where filtering by labels is enough

## Why JSON logs?

Structured JSON logs are still very useful with Loki.

Example log line:

```json
{
   "@timestamp": "2024-03-18T12:00:01.123Z",
   "level": "INFO",
   "message": "[service-a] trace=3f9a1b2c | The lazy panda sent a packet",
   "logger_name": "com.demo.LogApp",
   "APP_NAME": "service-a",
   "app": "logging-demo"
}
```
Benefits:

* easy to parse in Promtail
* consistent structure across services
* easier filtering by extracted fields
* better compatibility with dashboards and derived metrics

If Promtail is configured with a JSON stage, it can extract fields from each log line and turn selected fields into labels or keep them as structured metadata.

Example pipeline stage:
```yaml
pipeline_stages:
   - json:
        expressions:
           level: level
           app_name: APP_NAME
           message: message
```

Then you can query logs more precisely in Grafana.


### Summary

This project demonstrates a centralized logging pipeline using:

* **Java** services producing JSON logs
* **Promtail** scraping and forwarding logs
* **Loki** storing and indexing logs by labels
* **Grafana** for querying, filtering, and dashboards

Compared to EFK, this stack is lighter and simpler for container-based environments, while still giving powerful observability capabilities.