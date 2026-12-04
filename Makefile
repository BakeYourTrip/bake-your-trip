COMPOSE ?= docker compose

.PHONY: up down logs ps test seed openapi wsdl psql

up:
	$(COMPOSE) --profile dev-stubs up -d --build

down:
	$(COMPOSE) --profile '*' down

logs:
	$(COMPOSE) logs -f --tail=100 $(SVC)

ps:
	$(COMPOSE) ps

test:
	./mvnw -B -q test
	cd web && npm ci && npm test --silent

seed:
	$(COMPOSE) exec -T postgres psql -U byt_app -d byt < db/dev-seed/dev-seed.sql

psql:
	$(COMPOSE) exec postgres psql -U byt_app -d byt

openapi:
	curl -fsS http://localhost:8080/v3/api-docs.yaml -o openapi/openapi.yaml

wsdl:
	@for s in RefundService FareRuleService CancellationService ReissueService PaymentService; do \
	  echo http://localhost:8080/ws/$$s.wsdl; \
	done
