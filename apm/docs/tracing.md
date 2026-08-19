# Tracing

Örnek trace oluşturmak için `POST /api/orders` çağırın. Spring MVC giriş spanını oluşturur; `RestClient` W3C `traceparent` başlığını otomatik taşır ve payment-service aynı trace'in child spanı olarak görünür. Trace ID elle oluşturulmaz.

Business sınırları için az sayıda `Observation` kullanılır: `order.validate`, `order.persist`, `order.process-payment`, `payment.process`. `datasource-micrometer-spring-boot` JDBC çağrılarını da observation olarak ekler; bu nedenle `orders` tablosuna yapılan PostgreSQL sorguları trace ağacında ayrı span olarak görünür. SigNoz Trace Explorer'da `service.name` alanını `order-service` veya `payment-service` ile filtreleyin.
