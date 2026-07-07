# Documentación

Índice central de las guías técnicas de Sabore API. Punto de entrada para desarrolladores: [`../README.md`](../README.md). Contexto para agentes IA: [`../AGENTS.md`](../AGENTS.md).

| Guía                              | Contenido                                                                                          |
|-----------------------------------|----------------------------------------------------------------------------------------------------|
| [API y OpenAPI](api.md)           | Endpoints, JWT, ejemplos `curl`, errores RFC 7807. **Mantener sincronizada con Swagger.**          |
| [Desarrollo local](development.md)| Hot reload, IntelliJ, uploads locales, flujo de GitHub y Conventional Commits.                     |
| [Seed de datos de prueba](seed/seed.md) | Scripts `seed.sh` / `seed.ps1`, usuarios de prueba y emails para copiar.              |
| [Docker](docker.md)               | Pila Compose, imagen multi-etapa, volúmenes, red, PG 18 y troubleshooting.                         |
| [Deploy](deploy.md)               | Runbook paso a paso: `.env`, Firebase, Cloudflare/DNS, Caddy, secrets de GitHub y CD a `prod`.     |
| [Convenciones](conventions.md)    | Arquitectura por módulo, naming es/en, cabecera de archivos `.java`, plantilla para nuevos módulos.|
| [Revisiones pendientes](pending-reviews.md) | Qué quedó resuelto y qué falta de la revisión pre-producción (en lenguaje simple).       |
