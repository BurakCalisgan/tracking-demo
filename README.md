# Spring Boot + OpenTelemetry + SigNoz PoC

[Türkçe](#türkçe) | [English](#english)

## Türkçe

Java 21 ve Spring Boot 4.0.3 ile hazırlanmış iki mikroservisli observability referans projesidir. Java agent kullanılmaz; Spring Boot Actuator, Micrometer Observation, resmi `spring-boot-starter-opentelemetry` ve OTLP kullanılır.

İlk istek metni, referans olması için [prompt/prompt-readme.md](prompt/prompt-readme.md) altında saklanır.

### Mimari

```text
Client -> order-service :8080 -> PostgreSQL :5432
                              -> HTTP POST payment-service :8081
Her iki servis -> OTLP/HTTP collector :4318 -> SigNoz UI :3301
```

`POST /api/orders` aynı W3C trace içinde `order.validate`, PostgreSQL JDBC `query`, `order.process-payment`, HTTP client, payment-service HTTP server ve `payment.process` spanlarını üretir. Trace ID elle oluşturulmaz.

`infrastructure/docker/docker-compose.yml` uygulama servisleri ile demo PostgreSQL'i içerir. SigNoz için güncel resmi Foundry akışı kullanılır: [apm/signoz/casting.yaml](apm/signoz/casting.yaml), gerçek SigNoz Compose/image tanımlarını `apm/signoz/pours/deployment/compose.yaml` altında üretir.

### Gereksinimler ve başlatma

- Docker Desktop / Docker Compose; SigNoz için en az 4 GB Docker belleği
- Java 21 ve Maven 3.9+ (`mvn` PATH üzerinde)
- İlk kurulumda internet erişimi

```bash
chmod +x scripts/*.sh load-test/*.sh
./scripts/start.sh
```

| Bileşen | URL |
| --- | --- |
| SigNoz | http://localhost:3301 |
| order-service | http://localhost:8080 |
| payment-service | http://localhost:8081 |
| OTLP/HTTP collector | http://localhost:4318 |

```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8081/actuator/health
```

### API ve test senaryoları

| Senaryo | Komut | Beklenen |
| --- | --- | --- |
| Normal order | `curl -X POST http://localhost:8080/api/orders -H 'Content-Type: application/json' -d '{"productName":"MacBook Pro","amount":1000}'` | `201`, `PAID`, distributed trace |
| Slow payment | `curl -X POST http://localhost:8080/api/orders -H 'Content-Type: application/json' -d '{"productName":"Slow Payment","amount":500,"paymentSlow":true}'` | payment spanı ~1.7 sn |
| Failed payment | `curl -X POST http://localhost:8080/api/orders -H 'Content-Type: application/json' -d '{"productName":"Failed Payment","amount":750,"paymentFail":true}'` | `PAYMENT_FAILED`, payment HTTP 500 |
| Order listesi | `curl http://localhost:8080/api/orders` | PostgreSQL SELECT |
| Slow HTTP | `curl http://localhost:8080/api/demo/slow` | ~2 sn |
| HTTP 500 | `curl -i http://localhost:8080/api/demo/error` | HTTP 500 / error trace |

`paymentFail` ve `paymentSlow` opsiyoneldir; yokluklarında `false` kabul edilir.

### Trafik üretimi

```bash
./load-test/generate-traffic.sh        # %70 normal, %20 slow, %10 HTTP 500
./load-test/generate-errors.sh         # 500 çıktısı burada beklenen sonuçtur
./load-test/generate-slow-traffic.sh
COUNT=200 ./load-test/generate-traffic.sh
```

### SigNoz kullanımı

1. http://localhost:3301 adresini açıp zaman aralığını `Last 30 minutes` yapın.
2. **Services / APM** ekranında `order-service` ve `payment-service`i doğrulayın.
3. **Traces** ekranında `service.name = order-service` ile filtreleyip `http post /api/orders` trace'ini açın.
4. `payment-service` / `payment.process` alt spanı, servisler arası HTTP ve W3C propagation kanıtıdır.
5. PostgreSQL için `query` spanını açın. Attributes bölümünde `jdbc.datasource.driver=org.postgresql.Driver`, `jdbc.datasource.name=orders` ve `jdbc.query[0]` bulunur. SQL parametreleri güvenlik için `?` olarak maskelenir.
6. **Metrics Explorer** ekranında 10-20 saniye bekledikten sonra şu metricleri arayın:

```text
orders.created
orders.failed
payments.success
payments.failed
order.processing.duration.bucket
http.server.requests.count
http.server.requests.sum
http.server.requests.bucket
```

HTTP count/sum/bucket serileri request count, request rate, throughput, error rate ve p50/p95/p99 hesaplamaları içindir. Slow trafik ürettikten sonra endpoint, service ve HTTP status etiketleriyle filtreleyin.

### Beklenen sonuç ve test durumu

| Beklenen sonuç | Durum | Test / kanıt |
| --- | --- | --- |
| Normal HTTP request | Canlı doğrulandı | `POST /api/orders`, `/api/demo/normal` |
| Slow HTTP request | Canlı doğrulandı | `/api/demo/slow` ve slow payment |
| HTTP 500 | Canlı doğrulandı | `/api/demo/error`, failed payment |
| PostgreSQL operation | Canlı doğrulandı | JDBC `connection`, `query`, `generated-keys` spanları |
| Service-to-service HTTP | Canlı doğrulandı | order → payment `POST /api/payments` |
| Distributed trace | Canlı doğrulandı | Aynı trace ID'de order + payment spanları |
| Custom span | Canlı doğrulandı | `order.validate`, `order.persist`, `payment.process` |
| Custom business metric | Canlı doğrulandı | `orders.*`, `payments.*` SigNoz metrics deposunda |
| Request rate / throughput / error rate | Test edilebilir | Trafik scriptleri + `http.server.requests.*` |
| P50 / P95 / P99 | Test edilebilir | Slow trafik + HTTP histogram bucket'ları |
| SigNoz traces | Canlı doğrulandı | Traces Explorer |
| SigNoz services / APM | Test edilebilir | Services ekranında iki servisi açın |
| SigNoz dashboards | Test edilebilir | HTTP rate/error/latency panelleriyle dashboard oluşturun |
| SigNoz alerting documentation | Hazır | [apm/docs/alerting.md](apm/docs/alerting.md) |
| Traffic generation | Canlı doğrulandı | `load-test/` scriptleri |

Dashboard ve dış bildirim kanalı bağlı gerçek alert kuralı otomatik oluşturulmaz; kullanıcı/kanal seçimi gerektirdiğinden SigNoz UI'da manuel yapılır. Metricler ve alert eşik önerileri hazırdır.

### Yaşam döngüsü ve ek dokümanlar

```bash
./scripts/stop.sh
./scripts/reset.sh  # PostgreSQL demo verisini siler, SigNoz verisini korur
```

- [SigNoz kurulumu](apm/signoz/README.md)
- [Observability mimarisi](apm/docs/observability.md)
- [Tracing](apm/docs/tracing.md)
- [Metrics](apm/docs/metrics.md)
- [Alert önerileri](apm/docs/alerting.md)

## English

This is a Java 21 / Spring Boot 4.0.3 observability reference project with two microservices. It does not use a Java agent. Telemetry uses Spring Boot Actuator, Micrometer Observation, the official `spring-boot-starter-opentelemetry`, and OTLP.

The original Turkish task prompt is retained at [prompt/prompt-readme.md](prompt/prompt-readme.md) for reference.

### Architecture

```text
Client -> order-service :8080 -> PostgreSQL :5432
                              -> HTTP POST payment-service :8081
Both services -> OTLP/HTTP collector :4318 -> SigNoz UI :3301
```

`POST /api/orders` creates one W3C trace containing `order.validate`, PostgreSQL JDBC `query`, `order.process-payment`, the outbound HTTP client span, the payment-service HTTP server span, and `payment.process`. The application never creates trace IDs manually.

`infrastructure/docker/docker-compose.yml` contains the application services and demo PostgreSQL. SigNoz uses the current official Foundry flow: [apm/signoz/casting.yaml](apm/signoz/casting.yaml) renders the actual SigNoz Compose and image definitions to `apm/signoz/pours/deployment/compose.yaml`.

### Requirements and startup

- Docker Desktop / Docker Compose; allocate at least 4 GB of Docker memory for SigNoz
- Java 21 and Maven 3.9+ (`mvn` available in `PATH`)
- Internet access for the first startup

```bash
chmod +x scripts/*.sh load-test/*.sh
./scripts/start.sh
```

| Component | URL |
| --- | --- |
| SigNoz | http://localhost:3301 |
| Order service | http://localhost:8080 |
| Payment service | http://localhost:8081 |
| OTLP/HTTP collector | http://localhost:4318 |

```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8081/actuator/health
```

### API and manual test scenarios

| Scenario | Command | Expected result |
| --- | --- | --- |
| Normal order | `curl -X POST http://localhost:8080/api/orders -H 'Content-Type: application/json' -d '{"productName":"MacBook Pro","amount":1000}'` | `201`, `PAID`, distributed trace |
| Slow payment | `curl -X POST http://localhost:8080/api/orders -H 'Content-Type: application/json' -d '{"productName":"Slow Payment","amount":500,"paymentSlow":true}'` | payment span takes ~1.7 s |
| Failed payment | `curl -X POST http://localhost:8080/api/orders -H 'Content-Type: application/json' -d '{"productName":"Failed Payment","amount":750,"paymentFail":true}'` | `PAYMENT_FAILED`, payment HTTP 500 |
| List orders | `curl http://localhost:8080/api/orders` | PostgreSQL SELECT |
| Slow HTTP | `curl http://localhost:8080/api/demo/slow` | ~2 s response |
| HTTP 500 | `curl -i http://localhost:8080/api/demo/error` | HTTP 500 / error trace |

`paymentFail` and `paymentSlow` are optional and default to `false`.

### Generate traffic

```bash
./load-test/generate-traffic.sh        # 70% normal, 20% slow, 10% HTTP 500
./load-test/generate-errors.sh         # a 500 response is expected output
./load-test/generate-slow-traffic.sh
COUNT=200 ./load-test/generate-traffic.sh
```

### Using SigNoz

1. Open http://localhost:3301 and set the time range to `Last 30 minutes`.
2. In **Services / APM**, confirm `order-service` and `payment-service`.
3. In **Traces**, filter with `service.name = order-service` and open `http post /api/orders`.
4. The `payment-service` / `payment.process` child span proves the service-to-service HTTP call and W3C propagation.
5. Open a PostgreSQL `query` span. Its attributes include `jdbc.datasource.driver=org.postgresql.Driver`, `jdbc.datasource.name=orders`, and `jdbc.query[0]`. SQL argument values are deliberately masked as `?`.
6. In **Metrics Explorer**, wait 10-20 seconds if necessary, then search for:

```text
orders.created
orders.failed
payments.success
payments.failed
order.processing.duration.bucket
http.server.requests.count
http.server.requests.sum
http.server.requests.bucket
```

The HTTP count/sum/bucket series support request count, request rate, throughput, error rate, and p50/p95/p99 calculations. Generate slow traffic, then filter by endpoint, service, and HTTP status.

### Expected outcome and verification matrix

| Expected outcome | Status | Test / evidence |
| --- | --- | --- |
| Normal HTTP request | Verified live | `POST /api/orders`, `/api/demo/normal` |
| Slow HTTP request | Verified live | `/api/demo/slow` and slow payment |
| HTTP 500 | Verified live | `/api/demo/error`, failed payment |
| PostgreSQL operation | Verified live | JDBC `connection`, `query`, `generated-keys` spans |
| Service-to-service HTTP | Verified live | order → payment `POST /api/payments` |
| Distributed trace | Verified live | order and payment spans share one trace ID |
| Custom span | Verified live | `order.validate`, `order.persist`, `payment.process` |
| Custom business metric | Verified live | `orders.*`, `payments.*` in SigNoz metrics storage |
| Request rate / throughput / error rate | Ready to test | traffic scripts + `http.server.requests.*` |
| P50 / P95 / P99 | Ready to test | slow traffic + HTTP histogram buckets |
| SigNoz traces | Verified live | Traces Explorer |
| SigNoz services / APM | Ready to test | open both services in Services |
| SigNoz dashboards | Ready to test | create HTTP rate/error/latency panels |
| SigNoz alerting documentation | Available | [apm/docs/alerting.md](apm/docs/alerting.md) |
| Traffic generation | Verified live | scripts under `load-test/` |

Dashboard creation and a real alert rule connected to a notification channel are not created automatically, since they require a user and notification-channel choice in SigNoz. Required metrics and alert threshold guidance are already available.

### Lifecycle and further documentation

```bash
./scripts/stop.sh
./scripts/reset.sh  # removes demo PostgreSQL data and keeps SigNoz data
```

- [SigNoz installation](apm/signoz/README.md)
- [Observability architecture](apm/docs/observability.md)
- [Tracing](apm/docs/tracing.md)
- [Metrics](apm/docs/metrics.md)
- [Alert guidance](apm/docs/alerting.md)
