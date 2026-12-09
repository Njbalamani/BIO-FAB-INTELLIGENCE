# Contributing to BioFab Intelligence

Thanks for your interest. This is a reference/demonstration project; contributions that improve
correctness, clarity, tests or documentation are welcome.

## Getting started

1. Fork and clone the repository.
2. Create a branch from `main` (e.g. `feat/short-description`).
3. Make focused changes with tests where applicable.
4. Run the relevant checks locally (see below).
5. Open a pull request against `main` describing the change and its motivation.

## Local checks

```bash
# Backend
mvn -f backend/pom.xml test

# AI service
cd ai-service && python -m pytest tests -q

# Frontend
cd frontend && npm ci && npm run build
```

## Guidelines

- Keep the domain model and API consistent with existing conventions (`ApiResponse<T>` envelope,
  layered controller → service → repository).
- Do not commit secrets, real `.env` files, credentials or private datasets.
- Keep the "synthetic data" labelling and AI disclaimers intact — do not present simulated results
  as real or validated.
- Match existing code style (Java formatting, TypeScript strictness, Markdown structure).
- Update documentation and the changelog for user-visible changes.

## Reporting issues

Include reproduction steps, expected vs actual behaviour, and relevant logs (without secrets).

## Code of conduct

By participating you agree to abide by the [Code of Conduct](CODE_OF_CONDUCT.md).
