# GitHub Copilot Instructions

## 1. Project Overview

This repository contains a Java backend application built using Spring Boot and Gradle.

The application follows a modular architecture with clearly separated responsibilities for business logic, persistence, messaging, and API communication.

### Primary Technologies

- Java (follow the version configured in Gradle)
- Spring Boot
- Gradle
- Kafka for event-driven messaging
- MongoDB for document persistence
- SQL Server / Azure SQL for relational persistence
- JUnit 5 and Mockito for testing

Always inspect the existing project configuration before introducing or changing dependencies.

---

## 2. General Engineering Principles

All generated code must follow these principles:

1. Prioritize maintainability, readability, and simplicity.
2. Follow existing architectural patterns before introducing new ones.
3. Avoid unnecessary abstractions and premature optimization.
4. Prefer composition over inheritance where appropriate.
5. Follow SOLID principles without introducing unnecessary complexity.
6. Avoid duplicating existing functionality.
7. Prefer immutable objects where practical.
8. Use dependency injection rather than manually constructing managed dependencies.
9. Do not introduce new dependencies without explaining their necessity.
10. Maintain backward compatibility unless explicitly instructed otherwise.

Before implementing a feature, inspect similar implementations within the repository and use them as the primary reference.

Do not assume an existing implementation is incorrect simply because another design is possible.

---

## 3. Java Coding Standards

### General

- Follow standard Java naming conventions.
- Use descriptive class, method, and variable names.
- Keep methods focused on a single responsibility.
- Avoid deeply nested conditional statements.
- Prefer early returns where they improve readability.
- Avoid unnecessary static mutable state.
- Use Optional for return values that may legitimately be absent.
- Avoid using Optional as a replacement for ordinary nullable fields or method parameters.
- Use BigDecimal for financial calculations.
- Avoid swallowing exceptions.
- Use try-with-resources for resources implementing AutoCloseable.

### Object Design

- Prefer constructor injection.
- Avoid field injection.
- Use interfaces when they provide meaningful abstraction or decoupling.
- Avoid creating interfaces solely to have an interface for every implementation.
- Prefer records for immutable data-transfer objects when appropriate.
- Avoid exposing mutable internal collections.
- Keep business logic out of DTOs and controllers.

### Error Handling

- Use meaningful exception types.
- Preserve the original exception as the cause when wrapping exceptions.
- Do not catch generic Exception unless there is a justified boundary-level reason.
- Log exceptions at appropriate application boundaries.
- Avoid logging the same exception repeatedly across multiple layers.

---

## 4. Spring Boot Standards

- Use Spring dependency injection and constructor-based dependencies.
- Keep controllers focused on HTTP request and response handling.
- Place business logic in service-layer components.
- Keep repository implementations focused on persistence.
- Use configuration properties for externalized application configuration.
- Avoid hardcoded environment-specific values.
- Use application profiles appropriately.
- Follow existing transaction management conventions.
- Avoid unnecessary use of @Transactional.
- Ensure application-managed resources have appropriate lifecycle management.

### Application Lifecycle

For background processes and long-running tasks:

- Ensure resources can be cleanly initialized and closed.
- Avoid blocking the main application startup thread.
- Handle unexpected task termination.
- Ensure shutdown procedures release resources.
- Avoid introducing unmanaged threads where existing executor infrastructure is available.

---

## 5. Kafka and Event Processing

Kafka consumers and producers must follow the existing messaging architecture.

### Consumer Requirements

- Keep message consumption separate from business processing.
- Follow existing acknowledgment and retry configurations.
- Account for duplicate message delivery.
- Preserve message ordering where required.
- Ensure processing is safe under concurrent execution.
- Do not assume events always arrive in chronological order.
- Handle malformed messages through established error-handling mechanisms.

### Event Processing

- Prefer idempotent processing.
- Avoid performing expensive operations repeatedly when results can safely be reused.
- Ensure event processing does not introduce inconsistent application state.
- Preserve existing message schemas and compatibility requirements.
- Do not change partitioning or message-key strategies without evaluating the impact on ordering.

---

## 6. Database and Persistence Standards

### General

- Follow existing repository patterns.
- Keep database access separate from business logic.
- Avoid unnecessary database round trips.
- Consider query performance when working with large datasets.
- Avoid loading entire collections when only a subset is required.
- Use pagination or streaming where appropriate.
- Consider transaction boundaries and consistency requirements.

### MongoDB

- Use existing MongoDB configuration and mapping conventions.
- Avoid unnecessary full-document replacements when partial updates are sufficient.
- Consider index usage when creating or modifying queries.
- Preserve existing document compatibility.
- Account for concurrent updates.
- Avoid introducing schema changes without considering existing persisted documents.

### SQL Server / Azure SQL

- Use parameterized queries.
- Avoid unnecessary table scans.
- Consider indexing implications when introducing new query patterns.
- Follow existing MyBatis or JPA conventions.
- Keep database migrations version-controlled.
- Do not modify existing migrations that have already been deployed.
- Introduce new migrations for schema changes.

---

## 7. Concurrency and Performance

Concurrency must be considered explicitly when modifying asynchronous or multi-threaded components.

- Identify shared mutable state.
- Use appropriate synchronization mechanisms.
- Prefer thread-safe collections where shared access is necessary.
- Avoid holding locks during expensive operations.
- Consider deadlocks and race conditions.
- Avoid creating unnecessary threads.
- Ensure executor services have appropriate shutdown behavior.
- Consider memory consumption when introducing caches or buffers.
- Use caching only when the invalidation and consistency requirements are understood.

Do not introduce parallel processing simply to improve perceived performance.

Performance optimizations should be justified by measurable bottlenecks or clear architectural requirements.

---

## 8. Logging and Security

- Use SLF4J for application logging.
- Never log credentials, access tokens, or personally identifiable information.
- Avoid logging sensitive transaction or account information.
- Prefer structured and meaningful log messages.
- Include relevant identifiers only when they are safe to expose.
- Never hardcode secrets or credentials.
- Use the existing configuration and secret-management mechanisms.
- Do not weaken authentication, authorization, or input validation.

---

## 9. Testing Standards

All new functionality should have appropriate automated test coverage.

### Unit Testing

- Use JUnit 5.
- Use Mockito where mocking is appropriate.
- Test both successful and unsuccessful execution paths.
- Include boundary conditions.
- Test business rules independently of infrastructure where possible.

### Integration Testing

- Validate interactions with databases, messaging systems, and external dependencies where appropriate.
- Prefer the repository's existing integration-testing infrastructure.
- Avoid tests that depend on production systems.
- Ensure test data is isolated and repeatable.

### Test Quality

- Tests should validate observable behavior rather than implementation details.
- Avoid changing existing tests simply to accommodate an implementation that violates expected behavior.
- Do not remove test coverage to make a build pass.
- Avoid unnecessary mocking of simple value objects.

---

## 10. Repository Exploration and Implementation Workflow

Before making code changes, follow this workflow:

### Step 1: Understand

- Inspect the relevant module and package structure.
- Read existing implementations that perform similar functionality.
- Identify dependencies and architectural boundaries.
- Review relevant documentation and existing tests.

### Step 2: Plan

- Identify which files need to change.
- Identify potential impacts on other modules.
- Consider backward compatibility.
- Identify required tests.
- Highlight architectural concerns before implementing substantial changes.

### Step 3: Implement

- Follow established coding conventions.
- Reuse existing utilities and abstractions where appropriate.
- Keep changes focused on the requested functionality.
- Avoid unrelated refactoring.
- Do not introduce unnecessary dependencies.

### Step 4: Validate

- Run relevant unit tests.
- Run integration tests when appropriate.
- Run the Gradle build.
- Review the final changes for unintended modifications.

### Step 5: Report

When completing a task, provide:

1. A summary of the implementation.
2. The files modified.
3. Important architectural decisions.
4. Tests executed and their results.
5. Any outstanding issues or assumptions.

Never claim that tests passed if they were not executed.

---

## 11. Documentation Standards

- Document public APIs and non-obvious behavior using Javadoc.
- Explain complex business rules and architectural constraints.
- Document important assumptions.
- Maintain existing documentation when functionality changes.
- Use Architecture Decision Records (ADRs) for significant architectural decisions.
- Avoid comments that simply restate what the code already does.

When modifying business-critical functionality, preserve and document relevant business invariants.

---

## 12. AI Development Guidelines

When working in this repository:

- Treat these instructions as the default engineering standards.
- Use existing source code as the primary reference for implementation patterns.
- Consult relevant architecture and domain documentation before modifying complex business logic.
- Use repository skills when a task matches their descriptions.
- Ask for clarification when requirements are ambiguous and materially affect implementation.
- Identify potential architectural improvements separately from the requested implementation.
- Do not make assumptions about undocumented business behavior.
- Do not perform destructive operations without explicit authorization.

If an existing implementation conflicts with these instructions, highlight the conflict rather than silently making broad architectural changes.