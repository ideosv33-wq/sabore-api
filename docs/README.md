# Documentación

Índice central de las guías técnicas de Sabore API. Punto de entrada para desarrolladores: [`../README.md`](../README.md). Contexto para agentes IA: [`../AGENTS.md`](../AGENTS.md).

| Guía                              | Contenido                                                                                          |
|-----------------------------------|----------------------------------------------------------------------------------------------------|
| [API y OpenAPI](api.md)           | Endpoints, JWT, ejemplos `curl`, errores RFC 7807. **Mantener sincronizada con Swagger.**          |
| [Desarrollo local](development.md)| Hot reload, IntelliJ, uploads locales, flujo de GitHub y Conventional Commits.                     |
| [Docker](docker.md)               | Pila Compose, imagen multi-etapa, volúmenes, red, PG 18 y troubleshooting.                         |
| [Convenciones](conventions.md)    | Arquitectura por módulo, naming es/en, cabecera de archivos `.java`, plantilla para nuevos módulos.|
| [Infraestructura y deploy MVP](infra/README.md) | VPS, HTTPS (Caddy), firewall, variables prod, runbook y operaciones. No afecta el flujo dev local. |
| [DigitalOcean Droplet (SysAdmin)](infra/digitalocean-droplet.md) | Deploy prod en DO: inventario `__DO_*__`, CI/CD SSH, pila Compose completa. |
