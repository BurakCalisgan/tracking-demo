# Metrics

Micrometer sayaçları `orders.created`, `orders.failed`, `payments.success`, `payments.failed`; histogram timer ise `order.processing.duration` adlarıyla yayınlanır. HTTP için Spring'in `http.server.requests` metriği istek sayısı, hata oranı, endpoint, status ve latency yüzdelerini hesaplamak için kullanılır.

SigNoz Metrics Explorer'da servis filtresiyle `http.server.requests` ve özel metrikleri arayın. OTLP export aralığı 10 saniyedir.
