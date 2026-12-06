# Rules for Claude Code — oudluxe-commerce

## Project
Distributed Oudluxe order and inventory backend. Read docs/01-context-and-use-cases.md before any task; it is the source of truth for requirements, seed data, events and acceptance criteria.

## Stack
- Java 25, Spring Boot 4.2.x, Maven multi-module (parent pom.xml at the root)
- Modules: contracts, order-service, inventory-service, notification-service
- Spring Web MVC, Bean Validation, Spring for Apache Kafka (JSON events)
- Kafka runs from docker-compose.yml at the root (single broker, KRaft mode, localhost:9092)
- Tests: JUnit 5, Spring Boot Test, MockMvc, spring-kafka-test EmbeddedKafka

## Architecture
- Each service has packages: web, application, domain, infrastructure
- domain is plain Java: no Spring, no Kafka, no HTTP imports
- Ports (interfaces) live in domain; infrastructure implements them
- Services never share classes except event records in contracts
- Each service keeps its data in memory and owns it

## Code style
- No code comments
- Small classes, clear names, constructor injection
- Records for events, DTOs and value objects
- Money as BigDecimal with scale 2, HALF_UP

## Process
- Work only on the step you are given
- Compile and run tests before saying a step is done
- Append every prompt you receive to docs/prompts.md under a heading with its number and title
- Never commit or push unless the prompt says so
