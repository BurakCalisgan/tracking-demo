# Alerting

PoC için SigNoz Alerts ekranında aşağıdaki kuralları oluşturun:

- `http.server.requests` üzerinden 5 dakikada HTTP 5xx oranı %5 üzeri.
- `http.server.requests` p95 latency 1 saniye üzeri.
- `payments.failed` artışı sıfırdan büyük.

Eşikler demo amaçlıdır; üretimde SLO, trafik hacmi ve hata bütçesine göre ayarlanmalıdır.
