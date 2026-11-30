# optomist-app

## Docker Compose

`compose.yml` is the development stack: it starts PostgreSQL, pgAdmin, and a local Kafka/Zookeeper pair, then builds the backend and frontend.

```sh
docker compose -f compose.yml up --build
```

The development services are available at the frontend `http://localhost:8099`, backend `http://localhost:8083`, pgAdmin `http://localhost:8082`, and PostgreSQL `localhost:8081`. Set `MARKET_API_KEY` and `MARKET_URL` in your shell or a local `.env` file if you want to use the market-data integration.

`compose.prod.yml` does not start PostgreSQL, Kafka, or Zookeeper. It connects the backend to the shared production PostgreSQL database and external Kafka brokers using environment variables. Copy `.env.production.example` to `.env.production`, replace the placeholders, and keep the real file out of version control:

```sh
docker compose --env-file .env.production -f compose.prod.yml up --build -d
```

Set `API_URL` to the backend URL that browsers can reach and `CORS_ALLOWED_ORIGINS` to the frontend's exact origin(s). Production deployments should terminate HTTPS at a reverse proxy/load balancer and route the configured public frontend/backend URLs to the Compose ports. For Kafka requiring SASL, set the corresponding `SPRING_KAFKA_PROPERTIES_*` variables in `.env.production`.