---
applyTo: "**/*.java"
---

# Java Instructions

## Basic Conventions
- Use constructor injection.
- Follow existing package conventions.
- Use BigDecimal for financial calculations.
- Prefer immutable objects.
- Use SLF4J for logging.
- Avoid static mutable state.
- Logging should be done a need-to-know basis. Reduction of PII slipping into logs or unnecessary wording is preferred.

## OOP Conventions
- keep overloaded methods next to each other.
- Prefer simplicity to inheritance. Only create interfaces or base classes where applicable based on standard OOP paradigms.
- For any message or response type classes, we should use records for immutability

