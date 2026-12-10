# scala-fullstack

Scaffold a full-stack Scala 3 application from scratch, in the style of [world-of-scala](https://github.com/cheleb/world-of-scala): one sbt build with a ZIO + Tapir server on the JVM and a Scala.js client bundled by Vite.

## Install

```
/plugin install scala-fullstack --marketplace cheleb/claude-skills
```

## Usage

Ask Claude something like:

> build a Scala(JS) fullstack application, with Laminar as UI framework and zio-magnum as database layer

Claude asks which features you want, generates the project from tested templates, compiles it, and tells you how to run it.

## Features

| Feature | Adds |
|---|---|
| *(always)* | sbt multi-module build (`domain`, `shared`, `backend/server`, `client`), ZIO + zio-http + Tapir, Swagger at `/docs`, Scala.js + Vite, [sbt-fullstack-js](https://github.com/cheleb/sbt-fullstack-js) dev scripts, scalafmt / scalafix, `AGENTS.md` |
| `laminar` | [Laminar](https://laminar.dev) + [frontroute](https://frontroute.dev) |
| `ui5` | UI5 web components, forms derived from case classes ([laminar-form-derivation](https://github.com/cheleb/laminar-form-derivation)) |
| `webawesome` | [webawesome-laminar](https://github.com/nguyenyou/webawesome-laminar), derived forms |
| `tapir` | [zio-laminar-tapir](https://github.com/cheleb/zio-laminar-tapir): endpoints declared once in `shared`, called type-safely from Laminar |
| `magnum` | [ZIO-Magnum](https://github.com/cheleb/zio-magnum) on PostgreSQL, Flyway, ports & adapters modules, docker-compose (with a `Todo` example when there is no auth) |
| `auth` | Signup / login, PBKDF2 password hashing, JWT bearer tokens, secured endpoints and pages |
| `otel` | OpenTelemetry tracing and metrics (ZIO, Tapir, Magnum) |
| `docker` | Docker image with sbt-native-packager |
| `threejs` | Three.js through [threesjs](https://github.com/cheleb/ThreeScalaJS) |

Every feature combination is generated from the same templates. The ones in the test matrix compile and pass their tests.

## Requirements

To generate a project you need Python 3. To build and run it you need JDK 21+, sbt, [scala-cli](https://scala-cli.virtuslab.org/) and [bun](https://bun.sh), plus Docker for the database.

## Maintaining

- Template syntax: [`skills/scala-fullstack-init/references/template-language.md`](skills/scala-fullstack-init/references/template-language.md)
- Version bumps: `python3 skills/scala-fullstack-init/scripts/check_versions.py`
- Evals: `claude plugin eval plugins/scala-fullstack`
