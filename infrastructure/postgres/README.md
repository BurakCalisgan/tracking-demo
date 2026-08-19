# PostgreSQL

Docker Compose `postgres:17-alpine` ile `orders` veritabanını çalıştırır. `order-service`, Hibernate schema initialization (`ddl-auto=update`) yoluyla `orders` tablosunu oluşturur. Bu bilinçli olarak PoC için basit tutulmuştur; üretimde Liquibase/Flyway ile sürümlü migration kullanın.

Yerel bağlantı: `postgresql://orders:orders@localhost:5432/orders`.
