# InvestLens AI

Educational financial digital twin and investment scenario comparison prototype.

## Current scope
- Salary and expense affordability analysis
- Illustrative recurring deposit and mutual fund SIP comparison with transparent eligibility rules
- Profit/loss scenario projections and lump-sum calculator
- Salary reduction and emergency expense stress test
- REST API validation and automated tests

All rates, product constraints and platform names in the demo catalog are illustrative. They are not current financial offers. The tool does not execute transactions, promise returns or provide regulated investment advice.

## Run backend
Requires Java 21 and Maven.
```sh
cd backend
mvn test
mvn spring-boot:run
```
API: http://localhost:8080/api/health

Endpoints: GET /api/products, POST /api/budget, POST /api/recommendations,
POST /api/stress, POST /api/calculate. See FinancialProfile and controller DTOs for request schemas.

## Planned
React dashboard, verified product dataset, PostgreSQL persistence, optional local Ollama/Spring AI explanations, advanced simulation and report export. No API key or paid service is needed for the current calculations.

## Collaboration
Develop on stage. The repository owner reviews changes before merging into protected main.

## Acknowledgments
Developed with AI-assisted coding; review, test and disclose tools in the final hackathon submission.
