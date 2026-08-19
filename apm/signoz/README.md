# SigNoz (self-hosted)

Bu proje, SigNoz'un güncel ve resmi self-hosted Docker yöntemi olan Foundry'yi kullanır. `scripts/start.sh`, gerekirse `foundryctl` kurar ve bu dizindeki `casting.yaml`dan standart Docker Compose dosyalarını `pours/` altına üretir. Üretilen dosyalar `.gitignore` içindedir; PoC, SigNoz'un ClickHouse/collector bileşenlerini kopyalayıp elle yönetmez.

Başlatıldıktan sonra UI: [http://localhost:3301](http://localhost:3301). Uygulama containerları resmi collector'ın hostta yayınladığı `host.docker.internal:4318` OTLP/HTTP adresine gönderir. Linux için Compose `host-gateway` eşlemesi ekler.

Dağıtımı güncellemek için tekrar `./scripts/start.sh` çalıştırın; Foundry casting'i tekrar üretir ve uygular.

## Docker Compose ve image'lar nerede?

SigNoz image'ları `infrastructure/docker/docker-compose.yml` içine yazılmadı; bu dosya yalnızca PoC uygulamaları ve PostgreSQL'e aittir. Güncel resmi yöntem, `casting.yaml`ı Foundry ile render ederek SigNoz'un tüm bağımlı image'larını ve Compose dosyasını üretmektir. Başlatma sonrası gerçek dosya şuradadır:

```text
apm/signoz/pours/deployment/compose.yaml
```

Örneğin dosyada `signoz/signoz:latest`, `signoz/signoz-otel-collector:latest`, ClickHouse ve SigNoz metadata PostgreSQL image'ları bulunur. Projeye kopyalanmaz; Foundry tarafından sürümlü ve tekrar üretilebilir olduğu için `pours/` Git'e alınmaz.

```bash
./scripts/start.sh
docker compose -f apm/signoz/pours/deployment/compose.yaml config
docker compose -f apm/signoz/pours/deployment/compose.yaml images
```
