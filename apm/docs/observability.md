# Observability mimarisi

Uygulamalar Spring MVC, JPA ve Actuator bağımlılıklarını korur; OpenTelemetry starter bunların yerine geçmez. Actuator, Micrometer Observation ve resmi Spring Boot OpenTelemetry starter birlikte HTTP, RestClient ve JPA çevresindeki telemetry'yi sağlar. Trace'ler OTLP/HTTP ile SigNoz collector'a; Micrometer metrikleri ise OTLP meter registry ile aynı collector'a gider.

`OTEL_SERVICE_NAME` yerine `management.opentelemetry.resource-attributes.service.name` kullanılır. Docker'da endpointler collector servisine, IDE'de varsayılan olarak localhost'a işaret eder. Java agent veya JVM `-javaagent` parametresi yoktur.
