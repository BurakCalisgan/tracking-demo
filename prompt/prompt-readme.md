# TÜRKÇE PROMPT

`tracking-demo` isimli mevcut klasörün içinde tam çalışan, düzenli ve gerçek projelerde referans olarak kullanılabilecek bir **Spring Boot + OpenTelemetry + SigNoz observability Proof of Concept** oluştur.

Bu çalışma sadece örnek kod parçaları üretmemeli. Gerçek Maven tabanlı Java projeleri, Docker yapılandırmaları, PostgreSQL, SigNoz, trafik üretme scriptleri ve kapsamlı README dokümantasyonu oluşturmalıdır.

Ana amaç, daha sonra mevcut Spring Boot mikroservislerine observability eklerken bu repository'yi referans proje olarak kullanabilmektir.

## Temel Teknolojiler

Şunları kullan:

* Java 21
* Spring Boot 4.0.3
* Maven
* Spring MVC
* Spring Data JPA
* PostgreSQL
* Liquibase veya basit JPA schema initialization
* Spring Boot Actuator
* Spring Boot'un resmi OpenTelemetry starter'ı
* OpenTelemetry / OTLP
* SigNoz self-hosted
* Docker
* Docker Compose
* Bash / curl tabanlı basit trafik üretimi

Önemli:

OpenTelemetry Java Agent KULLANMA.

Şunu kullanma:

```text
-javaagent:opentelemetry-javaagent.jar
```

Deployment/JVM startup parametrelerine bağımlı bir çözüm oluşturma.

Spring Boot 4.0.3 ile uyumlu olacak şekilde Spring Boot'un resmi observability/OpenTelemetry yaklaşımını kullan.

Tercih edilen dependency:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-opentelemetry</artifactId>
</dependency>
```

Gerekliyse ayrıca:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```

kullan.

Mevcut gerçek projelerdeki `spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa` gibi dependency'lerin yerine OpenTelemetry koyulmadığını; observability dependency'lerinin bunlara EK olarak geldiğini mimaride koru.

---

# Klasör Yapısı

Mevcut:

```text
tracking-demo/
```

klasörü altında şu yapıyı oluştur:

```text
tracking-demo/
├── README.md
├── .gitignore
│
├── microservices/
│   ├── order-service/
│   │   ├── pom.xml
│   │   ├── Dockerfile
│   │   └── src/
│   │
│   └── payment-service/
│       ├── pom.xml
│       ├── Dockerfile
│       └── src/
│
├── apm/
│   ├── signoz/
│   │   └── README.md
│   │
│   └── docs/
│       ├── observability.md
│       ├── tracing.md
│       ├── metrics.md
│       └── alerting.md
│
├── infrastructure/
│   ├── docker/
│   │   └── docker-compose.yml
│   │
│   └── postgres/
│       └── README.md
│
├── load-test/
│   ├── generate-traffic.sh
│   ├── generate-errors.sh
│   └── generate-slow-traffic.sh
│
└── scripts/
    ├── start.sh
    ├── stop.sh
    └── reset.sh
```

Gerekirse küçük iyileştirmeler yapabilirsin ancak klasörlerin temel sorumluluklarını değiştirme.

---

# Spring Boot Projeleri

`microservices` altında iki GERÇEK Spring Boot Java projesi oluştur.

Her proje:

* Maven projesi olmalı
* Java 21 kullanmalı
* Spring Boot 4.0.3 kullanmalı
* `mvn clean package` ile derlenebilmeli
* executable Spring Boot JAR oluşturmalı
* Docker image olarak build edilebilmeli

## order-service

Artifact:

```text
order-service
```

Varsayılan port:

```text
8080
```

Önerilen ana dependency'ler:

```text
spring-boot-starter-webmvc
spring-boot-starter-data-jpa
spring-boot-starter-validation
spring-boot-starter-actuator
spring-boot-starter-opentelemetry
postgresql
```

Gerekirse Lombok kullanabilirsin fakat proje anlaşılır olsun.

Service name telemetry üzerinde:

```text
order-service
```

olarak görünmeli.

## payment-service

Artifact:

```text
payment-service
```

Varsayılan port:

```text
8081
```

Ana dependency'ler:

```text
spring-boot-starter-webmvc
spring-boot-starter-validation
spring-boot-starter-actuator
spring-boot-starter-opentelemetry
```

Service name telemetry üzerinde:

```text
payment-service
```

olarak görünmeli.

---

# PostgreSQL

Docker Compose üzerinden PostgreSQL çalıştır.

`order-service` PostgreSQL kullanmalı.

Basit bir `orders` tablosu oluştur.

Örnek entity:

```text
Order
- id
- productName
- amount
- status
- createdAt
```

Status:

```text
CREATED
PAID
PAYMENT_FAILED
```

JPA repository oluştur.

Amaç karmaşık domain tasarımı değil.

Amaç PostgreSQL işlemlerinin trace/latency üzerinde görülebilmesini sağlamaktır.

---

# Order API'leri

Şunları oluştur:

```http
GET /api/orders
```

Tüm order'ları getir.

DB SELECT çalıştırmalı.

---

```http
GET /api/orders/{id}
```

Tek order getir.

DB SELECT çalıştırmalı.

---

```http
POST /api/orders
```

Örnek request:

```json
{
  "productName": "MacBook Pro",
  "amount": 1000
}
```

Akış şöyle olsun:

```text
Client
  ↓
order-service
  ↓
order validation
  ↓
PostgreSQL INSERT
  ↓
payment-service
  ↓
payment processing
  ↓
order status update
  ↓
Response
```

Bu operasyon SigNoz üzerinde tek distributed trace içerisinde görülebilmeli.

---

# Demo Endpointleri

Observability test etmek için özellikle endpointler oluştur.

## Normal

```http
GET /api/demo/normal
```

Hızlı ve başarılı cevap dönsün.

---

## Slow

```http
GET /api/demo/slow
```

Yaklaşık 2 saniye beklesin.

Amaç:

* request latency
* p95
* p99

gözlemlemek.

---

## Error

```http
GET /api/demo/error
```

bilerek exception atsın.

Örnek:

```java
throw new IllegalStateException("Intentional observability demo error");
```

HTTP 500 dönmeli.

SigNoz trace üzerinde hata olarak görülebilmeli.

---

## Random

```http
GET /api/demo/random
```

Yaklaşık:

```text
70% normal
20% slow
10% HTTP 500
```

davranışı oluştursun.

Amaç sürekli trafik altında latency/error rate üretmek.

---

# Payment Service

Şunu oluştur:

```http
POST /api/payments
```

Normal durumda payment başarılı olsun.

Ayrıca:

```http
POST /api/payments?fail=true
```

HTTP 500 oluştursun.

Ve:

```http
POST /api/payments?slow=true
```

yaklaşık 1.5-2 saniye gecikmeli çalışsın.

İstenirse iki flag birlikte kullanılabilsin.

---

# Distributed Tracing

En önemli senaryolardan biri:

```http
POST /api/orders
```

SigNoz üzerinde concept olarak şöyle görünmeli:

```text
POST /api/orders
│
├── order-service
│   │
│   ├── order.validate
│   │
│   ├── order.persist
│   │
│   ├── PostgreSQL
│   │
│   └── POST payment-service
│
└── payment-service
    │
    └── payment.process
```

W3C Trace Context kullanılmalı.

Servisler arasında:

```text
traceparent
```

propagation otomatik çalışmalı.

Trace ID'leri elle oluşturma.

---

# Custom Span

Otomatik instrumentation'a ek olarak birkaç anlamlı business span oluştur.

Örnek:

```text
order.validate
order.persist
order.process-payment
payment.process
```

Spring Boot/Micrometer/OpenTelemetry yaklaşımına uygun API kullan.

Her methodu instrument etme.

Sadece anlamlı business operasyonlarını göster.

---

# Custom Metrics

Aşağıdaki gibi custom application metricleri oluştur:

```text
orders.created
orders.failed
payments.success
payments.failed
```

Ayrıca uygunsa:

```text
order.processing.duration
```

histogram/timer ekle.

Spring Boot 4 observability altyapısıyla uyumlu, idiomatic yaklaşım kullan.

---

# HTTP Metrics

SigNoz üzerinden en az şunları gözlemleyebilmeliyiz:

```text
request count
request rate
throughput
error rate
latency
p50
p95
p99
HTTP status
endpoint
service
```

---

# SigNoz

SigNoz self-hosted Docker kurulumu oluştur.

Mümkün olduğunca resmi ve güncel SigNoz Docker yaklaşımını kullan.

SigNoz'un kendi bağımlılıklarını gereksiz yere elle yeniden tasarlama.

SigNoz UI localhost üzerinden erişilebilir olmalı.

README'de gerçek URL'yi belirt.

Örneğin:

```text
http://localhost:3301
```

gerçek kurulum farklı port kullanıyorsa gerçek portu yaz.

---

# OpenTelemetry / OTLP

Spring Boot servisleri telemetry'yi SigNoz OpenTelemetry Collector'a OTLP ile göndermeli.

Tercihen OTLP HTTP kullan.

Örnek container endpoint:

```text
http://signoz-otel-collector:4318
```

Ancak resmi SigNoz Docker yapılandırmasındaki gerçek service name neyse onu kullan.

Configuration mümkün olduğunca Spring Boot `application.yml` ve Docker environment variable'ları üzerinden yapılmalı.

Örneğin service name farklı olabilmeli.

---

# Docker Compose

Ana compose:

```text
infrastructure/docker/docker-compose.yml
```

altında olsun.

Tek Docker Compose stack ile en az:

```text
order-service
payment-service
postgres
SigNoz
SigNoz OpenTelemetry Collector
SigNoz dependencies
```

çalışmalı.

Container-to-container communication için `localhost` kullanma.

Docker DNS/service names kullan.

Örneğin:

```text
order-service → http://payment-service:8081
```

---

# Dockerfile

Her Spring Boot projesi için düzgün Dockerfile oluştur.

Mümkünse multi-stage build kullan.

Örnek yaklaşım:

```text
Maven build image
      ↓
runtime JRE image
```

Java 21 kullan.

---

# Health Checks

Docker health checks ekle.

En az:

```text
PostgreSQL
order-service
payment-service
```

kontrol edilsin.

Actuator:

```text
/actuator/health
```

kullanılabilir.

---

# Actuator

Her iki serviste Actuator aktif olsun.

En az:

```text
health
info
metrics
```

endpointleri demo için erişilebilir olsun.

Security ekleme.

Bu PoC observability odaklıdır.

---

# Load Test

`load-test` klasöründe bash/curl scriptleri oluştur.

## generate-traffic.sh

Karışık trafik oluştursun:

* normal request
* GET orders
* POST order
* random endpoint
* bazı slow requestler
* bazı error requestler

---

## generate-errors.sh

Yüksek miktarda HTTP 500 üretsin.

Amaç error-rate alert tetikleyebilmek.

---

## generate-slow-traffic.sh

Sürekli `/api/demo/slow` veya payment `slow=true` çağrıları yapsın.

Amaç p95/p99 latency yükseltmek.

Scriptleri executable yap.

---

# Alerting

SigNoz'da en az şu alert senaryolarını dokümante et.

## Error Rate Alert

Concept:

```text
HTTP 5xx error rate > 10%
for 5 minutes
```

## Latency Alert

```text
P95 latency > 1000 ms
for 5 minutes
```

## Business Metric Alert

```text
payments.failed > 5
```

uygun zaman aralığında.

SigNoz API/provisioning stabil ve kolay değilse alertleri otomatik yaratmaya çalışma.

Bunun yerine:

```text
apm/docs/alerting.md
```

dosyasında SigNoz UI üzerinden adım adım oluşturma talimatı yaz.

Unsupported configuration syntax uydurma.

---

# README

Root:

```text
tracking-demo/README.md
```

çok kaliteli ve anlaşılır olsun.

Şunları açıklasın:

## Architecture

ASCII diagram ekle:

```text
Client
   │
   ▼
order-service
   │
   ├──── PostgreSQL
   │
   └──── payment-service
                 │
                 ▼

order-service ──────┐
payment-service ─────┼── OTLP ──► SigNoz Collector ──► SigNoz
                    │
```

---

## Start

Root dizinden kolay çalıştırma sağla.

Tercihen:

```bash
./scripts/start.sh
```

veya:

```bash
docker compose -f infrastructure/docker/docker-compose.yml up --build
```

---

## Stop

```bash
./scripts/stop.sh
```

---

## Reset

Volumes dahil tamamen temizlemek için:

```bash
./scripts/reset.sh
```

---

## URLs

Listele:

```text
order-service
payment-service
SigNoz
PostgreSQL
Actuator endpoints
```

---

## Example curl Requests

Tüm önemli endpointler için örnek ver.

---

## Observability Demo Scenarios

En az şu senaryoları sırayla açıkla:

### Scenario 1 — Normal Request

Normal request gönder ve SigNoz'da trace bul.

### Scenario 2 — Distributed Trace

Order oluştur.

Trace üzerinde:

```text
order-service
→ PostgreSQL
→ payment-service
```

zincirini göster.

### Scenario 3 — Slow Request

Slow endpoint çağır.

Latency ve p95/p99 etkisini göster.

### Scenario 4 — Error

Error endpoint çağır.

500 ve failed trace göster.

### Scenario 5 — Alert

Error generator çalıştır ve alert'in tetiklenmesini sağla.

### Scenario 6 — Custom Metric

Order/payment üret.

Business metricleri göster.

---

# Observability Documentation

`apm/docs/observability.md` içinde kısa ama teknik olarak doğru şekilde açıkla:

```text
OpenTelemetry nedir?
SigNoz nedir?
OTLP nedir?
Trace nedir?
Span nedir?
Trace ID nedir?
Distributed tracing nedir?
Metrics nedir?
Latency nedir?
Throughput nedir?
Error rate nedir?
p50 nedir?
p95 nedir?
p99 nedir?
```

---

# Tracing Documentation

`apm/docs/tracing.md` içinde örnek trace'i açıkla.

Örneğin:

```text
POST /api/orders                420 ms
│
├── order.validate                4 ms
├── PostgreSQL INSERT            28 ms
├── POST payment-service        290 ms
│      └── payment.process      270 ms
└── PostgreSQL UPDATE            21 ms
```

Şu sorunun nasıl cevaplandığını anlat:

```text
Bu request neden 420 ms sürdü?
```

---

# Metrics Documentation

`apm/docs/metrics.md` içinde:

```text
request count
request rate
error rate
latency
p50
p95
p99
orders.created
payments.failed
```

metriclerini anlat.

---

# Kod Kalitesi

Kod:

* gerçek ve derlenebilir olsun
* pseudo-code olmasın
* gereksiz abstraction kullanmasın
* sade ve öğretici olsun
* package yapısı düzgün olsun
* DTO / Entity / Repository / Service / Controller ayrımı mantıklı olsun

---

# Çalıştırma ve Doğrulama

Dosyaları oluşturduktan sonra mümkünse gerçekten çalıştır.

En az şu kontrolleri yap:

1. `order-service` Maven build başarılı mı?
2. `payment-service` Maven build başarılı mı?
3. Docker image build oluyor mu?
4. Docker Compose syntax geçerli mi?
5. PostgreSQL ayağa kalkıyor mu?
6. order-service DB'ye bağlanıyor mu?
7. payment-service ayağa kalkıyor mu?
8. order-service payment-service'i çağırabiliyor mu?
9. `GET /api/demo/normal` çalışıyor mu?
10. `GET /api/demo/error` 500 dönüyor mu?
11. `GET /api/demo/slow` yaklaşık 2 saniye sürüyor mu?
12. `POST /api/orders` distributed işlem yapabiliyor mu?
13. Spring Boot OTLP configuration SigNoz Collector'a doğru işaret ediyor mu?

Encounter edilen build veya configuration hatalarını düzelt.

Core functionality için TODO bırakma.

---

# Scope

Şimdilik Angular oluşturma.

İlk PoC tamamen backend observability üzerine olsun.

Daha sonra projeye:

```text
tracking-demo/frontend/
```

altında Angular uygulaması eklenecek.

İlk hedef:

```text
Spring Boot
     ↓
Spring Boot
     ↓
PostgreSQL
     ↓
OpenTelemetry / OTLP
     ↓
SigNoz
```

zincirini kusursuz çalıştırmak.

---

# Beklenen Sonuç

Tamamlandığında aşağıdaki senaryolar çalışıyor olmalı:

```text
Normal HTTP request           ✅
Slow HTTP request             ✅
HTTP 500                      ✅
PostgreSQL operation          ✅
Service-to-service HTTP       ✅
Distributed trace             ✅
Custom span                   ✅
Custom business metric        ✅
Request rate                  ✅
Throughput                    ✅
Error rate                    ✅
P50                           ✅
P95                           ✅
P99                           ✅
SigNoz traces                 ✅
SigNoz services/APM           ✅
SigNoz dashboards             ✅
SigNoz alerting documentation ✅
Traffic generation            ✅
```

Çalışmayı bitirdikten sonra bana kısa bir summary ver:

* hangi klasörleri oluşturdun
* hangi Spring Boot projelerini oluşturdun
* kullanılan dependency'ler
* Docker Compose içindeki servisler
* nasıl başlatılır
* SigNoz URL
* OTLP endpoint
* test edilecek ilk 5 senaryo
* gerçekten doğruladığın noktalar
* doğrulayamadığın noktalar varsa nedenleri

---

# ENGLISH PROMPT

Inside the existing `tracking-demo` directory, create a complete, runnable and well-structured **Spring Boot + OpenTelemetry + SigNoz observability Proof of Concept** that can later be used as a reference when adding observability to existing production Spring Boot microservices.

Do not generate only snippets or pseudo-code.

Create real Maven-based Java projects, Docker configuration, PostgreSQL infrastructure, SigNoz configuration, traffic-generation scripts and comprehensive documentation.

## Technology Stack

Use:

* Java 21
* Spring Boot 4.0.3
* Maven
* Spring MVC
* Spring Data JPA
* PostgreSQL
* Spring Boot Actuator
* Spring Boot's official OpenTelemetry starter
* OpenTelemetry / OTLP
* SigNoz self-hosted
* Docker
* Docker Compose
* Bash/curl based traffic generation

Important:

Do NOT use the OpenTelemetry Java Agent.

Do NOT require:

```text
-javaagent:opentelemetry-javaagent.jar
```

The target environment may not allow JVM startup or deployment-level modifications.

Use the Spring Boot 4.0.3 native observability/OpenTelemetry integration.

Preferred dependency:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-opentelemetry</artifactId>
</dependency>
```

Also use Actuator where needed:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```

Do not replace existing Spring Boot dependencies such as WebMVC or Data JPA.

Observability dependencies must be added on top of the normal Spring Boot application dependencies.

---

# Directory Structure

Inside the existing:

```text
tracking-demo/
```

directory, create:

```text
tracking-demo/
├── README.md
├── .gitignore
│
├── microservices/
│   ├── order-service/
│   │   ├── pom.xml
│   │   ├── Dockerfile
│   │   └── src/
│   │
│   └── payment-service/
│       ├── pom.xml
│       ├── Dockerfile
│       └── src/
│
├── apm/
│   ├── signoz/
│   │   └── README.md
│   │
│   └── docs/
│       ├── observability.md
│       ├── tracing.md
│       ├── metrics.md
│       └── alerting.md
│
├── infrastructure/
│   ├── docker/
│   │   └── docker-compose.yml
│   │
│   └── postgres/
│       └── README.md
│
├── load-test/
│   ├── generate-traffic.sh
│   ├── generate-errors.sh
│   └── generate-slow-traffic.sh
│
└── scripts/
    ├── start.sh
    ├── stop.sh
    └── reset.sh
```

Small improvements are acceptable, but preserve the responsibility of each main directory.

---

# Spring Boot Applications

Create two REAL Spring Boot Java applications under `microservices`.

Each application must:

* be a Maven project
* use Java 21
* use Spring Boot 4.0.3
* compile with `mvn clean package`
* create an executable Spring Boot JAR
* be Docker-buildable

## order-service

Artifact:

```text
order-service
```

Default port:

```text
8080
```

Recommended dependencies:

```text
spring-boot-starter-webmvc
spring-boot-starter-data-jpa
spring-boot-starter-validation
spring-boot-starter-actuator
spring-boot-starter-opentelemetry
postgresql
```

Telemetry service name:

```text
order-service
```

## payment-service

Artifact:

```text
payment-service
```

Default port:

```text
8081
```

Recommended dependencies:

```text
spring-boot-starter-webmvc
spring-boot-starter-validation
spring-boot-starter-actuator
spring-boot-starter-opentelemetry
```

Telemetry service name:

```text
payment-service
```

---

# PostgreSQL

Run PostgreSQL using Docker Compose.

`order-service` must use PostgreSQL.

Create a simple `orders` table.

Suggested entity:

```text
Order
- id
- productName
- amount
- status
- createdAt
```

Statuses:

```text
CREATED
PAID
PAYMENT_FAILED
```

Create a Spring Data JPA repository.

The objective is not complex domain modeling.

The objective is to make database activity and latency visible in observability data.

---

# Order APIs

Create:

```http
GET /api/orders
```

Return all orders and perform a PostgreSQL SELECT.

Create:

```http
GET /api/orders/{id}
```

Return a single order.

Create:

```http
POST /api/orders
```

Example body:

```json
{
  "productName": "MacBook Pro",
  "amount": 1000
}
```

Expected flow:

```text
Client
  ↓
order-service
  ↓
order validation
  ↓
PostgreSQL INSERT
  ↓
payment-service
  ↓
payment processing
  ↓
order status update
  ↓
Response
```

This entire operation should be visible as one distributed trace in SigNoz.

---

# Demo Endpoints

Create intentionally observable behavior.

## Normal

```http
GET /api/demo/normal
```

Return a fast successful response.

## Slow

```http
GET /api/demo/slow
```

Wait approximately 2 seconds.

Use this to demonstrate:

* latency
* p95
* p99

## Error

```http
GET /api/demo/error
```

Deliberately throw an exception:

```java
throw new IllegalStateException("Intentional observability demo error");
```

Return HTTP 500.

The trace should be marked as failed/error where supported.

## Random

```http
GET /api/demo/random
```

Approximately:

```text
70% normal
20% slow
10% HTTP 500
```

Use this for continuous realistic telemetry generation.

---

# Payment Service

Create:

```http
POST /api/payments
```

Normal calls succeed.

Support:

```http
POST /api/payments?fail=true
```

which returns HTTP 500.

Also support:

```http
POST /api/payments?slow=true
```

which waits approximately 1.5–2 seconds.

Allow both parameters together if reasonable.

---

# Distributed Tracing

One of the most important scenarios is:

```http
POST /api/orders
```

The SigNoz trace should conceptually resemble:

```text
POST /api/orders
│
├── order-service
│   │
│   ├── order.validate
│   ├── order.persist
│   ├── PostgreSQL
│   └── POST payment-service
│
└── payment-service
    └── payment.process
```

Use W3C Trace Context.

Propagation through:

```text
traceparent
```

must work automatically between services.

Never manually generate trace IDs.

---

# Custom Spans

In addition to automatic instrumentation, create a few meaningful business spans.

Examples:

```text
order.validate
order.persist
order.process-payment
payment.process
```

Use the idiomatic Spring Boot / Micrometer / OpenTelemetry approach.

Do not instrument every method.

Only add spans where they provide useful business-level trace information.

---

# Custom Metrics

Create useful application metrics such as:

```text
orders.created
orders.failed
payments.success
payments.failed
```

Optionally add:

```text
order.processing.duration
```

as a histogram or timer.

Use an idiomatic implementation compatible with Spring Boot 4 observability.

---

# HTTP Metrics

It should be possible to inspect the following in SigNoz:

```text
request count
request rate
throughput
error rate
latency
p50
p95
p99
HTTP status
endpoint
service
```

---

# SigNoz

Run SigNoz self-hosted using Docker.

Prefer the official and current SigNoz Docker-based self-hosted architecture.

Do not unnecessarily reinvent SigNoz infrastructure.

Expose the SigNoz UI on localhost.

Document the actual URL.

Example:

```text
http://localhost:3301
```

Use the real configured port if different.

---

# OpenTelemetry / OTLP

Spring Boot applications must export telemetry to the SigNoz OpenTelemetry Collector using OTLP.

Prefer OTLP HTTP.

Example container endpoint:

```text
http://signoz-otel-collector:4318
```

Use the actual collector service name from the chosen SigNoz setup.

Use Spring Boot configuration and environment variables where appropriate.

---

# Docker Compose

Place the main compose file at:

```text
infrastructure/docker/docker-compose.yml
```

The stack should include at least:

```text
order-service
payment-service
postgres
SigNoz
SigNoz OpenTelemetry Collector
required SigNoz dependencies
```

Do not use `localhost` for container-to-container communication.

Use Docker DNS/service names.

For example:

```text
order-service → http://payment-service:8081
```

---

# Dockerfiles

Create a proper Dockerfile for each Spring Boot application.

Prefer multi-stage builds.

Conceptually:

```text
Maven build image
      ↓
Java 21 runtime image
```

---

# Health Checks

Add useful Docker health checks for at least:

```text
PostgreSQL
order-service
payment-service
```

Use:

```text
/actuator/health
```

where appropriate.

---

# Actuator

Enable Actuator on both services.

Expose at least:

```text
health
info
metrics
```

for demo purposes.

Do not add authentication/security to this PoC.

---

# Load Testing

Create Bash/curl traffic-generation scripts.

## generate-traffic.sh

Generate mixed traffic:

* normal calls
* GET orders
* POST orders
* random calls
* occasional slow calls
* occasional failing calls

## generate-errors.sh

Generate a high volume of HTTP 500 responses.

Use it to demonstrate error-rate alerting.

## generate-slow-traffic.sh

Repeatedly call slow endpoints.

Use it to increase p95/p99 latency.

Make the scripts executable.

---

# Alerting

Document at least these SigNoz alerts.

## Error Rate

Conceptually:

```text
HTTP 5xx error rate > 10%
for 5 minutes
```

## Latency

```text
P95 latency > 1000 ms
for 5 minutes
```

## Business Metric

```text
payments.failed > 5
```

within an appropriate evaluation window.

If automated alert provisioning is not stable or straightforward, do NOT invent unsupported configuration.

Instead write precise UI instructions in:

```text
apm/docs/alerting.md
```

---

# Root README

Create a high-quality:

```text
tracking-demo/README.md
```

Include an architecture diagram such as:

```text
Client
   │
   ▼
order-service
   │
   ├──── PostgreSQL
   │
   └──── payment-service

order-service ──────┐
payment-service ─────┼── OTLP ──► SigNoz Collector ──► SigNoz
                    │
```

Document how to start:

```bash
./scripts/start.sh
```

or:

```bash
docker compose -f infrastructure/docker/docker-compose.yml up --build
```

Document how to stop:

```bash
./scripts/stop.sh
```

Document how to completely reset:

```bash
./scripts/reset.sh
```

List all important URLs.

Provide example curl requests.

---

# Observability Demo Scenarios

Document at least these scenarios.

## Scenario 1 — Normal Request

Send a normal request and locate the trace in SigNoz.

## Scenario 2 — Distributed Trace

Create an order.

Verify the trace shows:

```text
order-service
→ PostgreSQL
→ payment-service
```

## Scenario 3 — Slow Request

Call the slow endpoint.

Inspect latency and eventually p95/p99 impact.

## Scenario 4 — Error

Call the failing endpoint.

Inspect HTTP 500 and failed trace.

## Scenario 5 — Alert

Run the error generator and demonstrate alert triggering.

## Scenario 6 — Custom Metrics

Create orders and payments and inspect business metrics.

---

# Observability Documentation

In:

```text
apm/docs/observability.md
```

briefly but accurately explain:

```text
What is OpenTelemetry?
What is SigNoz?
What is OTLP?
What is a trace?
What is a span?
What is a Trace ID?
What is distributed tracing?
What are metrics?
What is latency?
What is throughput?
What is error rate?
What are p50, p95 and p99?
```

---

# Tracing Documentation

In:

```text
apm/docs/tracing.md
```

explain a trace such as:

```text
POST /api/orders                420 ms
│
├── order.validate                4 ms
├── PostgreSQL INSERT            28 ms
├── POST payment-service        290 ms
│      └── payment.process      270 ms
└── PostgreSQL UPDATE            21 ms
```

Explain how this answers:

```text
Why did this request take 420 ms?
```

---

# Metrics Documentation

In:

```text
apm/docs/metrics.md
```

explain:

```text
request count
request rate
error rate
latency
p50
p95
p99
orders.created
payments.failed
```

---

# Code Quality

The generated code must:

* be real and compilable
* contain no pseudo-code for core functionality
* avoid unnecessary abstractions
* remain easy to understand
* have reasonable package structure
* separate Controller / Service / Repository / DTO / Entity responsibilities

---

# Build and Verification

After generating the project, validate as much as the environment allows.

At minimum check:

1. Does `order-service` build successfully with Maven?
2. Does `payment-service` build successfully with Maven?
3. Do Docker images build?
4. Is Docker Compose syntax valid?
5. Does PostgreSQL start?
6. Can order-service connect to PostgreSQL?
7. Does payment-service start?
8. Can order-service call payment-service?
9. Does `GET /api/demo/normal` succeed?
10. Does `GET /api/demo/error` return 500?
11. Does `GET /api/demo/slow` take approximately 2 seconds?
12. Does `POST /api/orders` perform the distributed operation?
13. Is OTLP configured to point to the SigNoz Collector?

Fix build and configuration errors encountered.

Do not leave TODO placeholders for core functionality.

---

# Scope

Do NOT create Angular yet.

The first PoC focuses entirely on backend observability.

Angular will later be added under:

```text
tracking-demo/frontend/
```

The first objective is to make this chain work reliably:

```text
Spring Boot
     ↓
Spring Boot
     ↓
PostgreSQL
     ↓
OpenTelemetry / OTLP
     ↓
SigNoz
```

---

# Expected Final Result

The PoC should demonstrate:

```text
Normal HTTP request           ✅
Slow HTTP request             ✅
HTTP 500                      ✅
PostgreSQL operation          ✅
Service-to-service HTTP       ✅
Distributed trace             ✅
Custom span                   ✅
Custom business metric        ✅
Request rate                  ✅
Throughput                    ✅
Error rate                    ✅
P50                           ✅
P95                           ✅
P99                           ✅
SigNoz traces                 ✅
SigNoz services/APM           ✅
SigNoz dashboards             ✅
SigNoz alerting documentation ✅
Traffic generation            ✅
```

When finished, provide a concise summary containing:

* directories created
* Spring Boot applications created
* dependencies used
* Docker Compose services
* startup instructions
* SigNoz URL
* OTLP endpoint
* first five recommended demo scenarios
* what was actually verified
* anything that could not be verified and why
