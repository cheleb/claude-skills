---
name: scala-fullstack-init
description: Scaffold a new full-stack Scala 3 + Scala.js project from scratch. It creates a multi-module sbt build (domain, shared, backend/server, client), a ZIO + Tapir server, and a Scala.js client bundled by Vite with sbt-fullstack-js. Optional features are Laminar, UI5 or WebAwesome web components, zio-tapir-laminar (type-safe endpoints shared by server and client), zio-magnum + PostgreSQL + Flyway, login/JWT authentication, OpenTelemetry, Docker and Three.js. Use this skill whenever someone wants to start, bootstrap, scaffold, generate or "init" a Scala or ScalaJS web app, fullstack/full-stack Scala project, ZIO web server with a Scala.js frontend, or Laminar app, even if they name only some of the pieces (e.g. "build a Scala(JS) fullstack application with Laminar and zio-magnum", "new ZIO + Laminar project", "start a Scala web app with a Postgres backend").
---

# Scala full-stack project initializer

Generates a ready-to-run sbt multi-module project modeled on [world-of-scala](https://github.com/cheleb/world-of-scala): Scala 3 on the JVM (ZIO, zio-http, Tapir) and in the browser (Scala.js, Vite), in a single build.

A bundled generator renders the project from templates. Each feature combination has been compiled. Hand-written builds of this size tend to drift: plugin versions that don't match, Scala.js linker settings, the Vite plugin's `cwd`, cross-project wiring. So use the generator rather than writing the files yourself, and keep your own effort for what comes after.

## 1. Work out what to generate

You need four things: the **features**, a **project name**, a **base package**, and a **target directory**.

**Features.** First map what the user asked for onto the feature ids:

| Feature id | User might say | What it adds |
|---|---|---|
| `laminar` | Laminar, reactive UI | Laminar + frontroute routing, Header/Router/HomePage |
| `ui5` | UI5, SAP web components | UI5 web components, forms derived from case classes (excludes `webawesome`) |
| `webawesome` | WebAwesome, web awesome, Shoelace-like | webawesome-laminar, derived forms (excludes `ui5`) |
| `tapir` | zio-tapir-laminar, zio-laminar-tapir, shared endpoints, typed API client | Endpoints in `shared`, `BaseController`/`Routes` server side, `.emit(bus)` calls from Laminar |
| `magnum` | zio-magnum, Magnum, Postgres, database layer | `backend/domain` ports, `backend/persistence/magnum` adapters, Hikari, Flyway, docker-compose. Without `auth`, it also generates a `Todo` example (table, port, adapter, service, `/api/todos` endpoints) |
| `auth` | basic authentication, login, signup, JWT, users | Users, PBKDF2 hashing, JWT, secured endpoint, login/signup/profile pages |
| `otel` | OpenTelemetry, tracing, metrics, observability | ZIOpenTelemetryAppDefault, Tapir tracing and metrics interceptors, Magnum tracing |
| `docker` | Docker, container image | sbt-native-packager Docker settings |
| `threejs` | Three.js, 3D, WebGL | threesjs facade + a spinning-cube component |

The generator resolves dependencies itself: `auth` adds `tapir`, which adds `laminar`. `threejs`, `ui5` and `webawesome` also add `laminar`. `auth` without `magnum` gets an in-memory user store. You can run `python3 <skill-dir>/scripts/generate.py --list-features` for the authoritative list and the aliases it accepts.

The user wants to be **asked which features to include**, so they can pick ones they hadn't thought of. Ask one consolidated round of questions before generating, with what they already named preselected or marked as already chosen. Skip the round only if they explicitly said not to ask ("no questions", "just the defaults", "only Laminar and nothing else") or have already listed every choice. If a question tool such as AskUserQuestion is available, use it, since it limits each question to 4 options. A layout that fits:

1. **UI** (single choice): Laminar only / Laminar + UI5 / Laminar + WebAwesome / plain Scala.js (no Laminar)
2. **Backend** (multi-select): zio-tapir-laminar / zio-magnum (PostgreSQL) / Authentication (login + JWT) / OpenTelemetry
3. **Extras** (multi-select): Docker image / Three.js
4. **Name & package**: propose a default derived from the request (e.g. "Todo App", `com.example.todo`) and let them type another through "Other".

Without a question tool, ask the same thing as a short plain-text list. Wait for the answers before generating.

**Name / package / directory defaults.** If the user hasn't given them, derive a name from their description ("a todo app" becomes "Todo App") or use "My App". Use `com.example.<id>` as the package, with the id lowercased and stripped to letters/digits. Put the project in `./<project-id>` under the current working directory. Generating inside an existing non-empty directory needs `--force`. Before using it, confirm that the user really wants files written in there, because the generator overwrites files whose names collide.

## 2. Generate

```bash
python3 <skill-dir>/scripts/generate.py \
  --name "Todo App" \
  --package com.acme.todo \
  --features laminar,magnum \
  --dir ./todo-app
```

The script prints a JSON summary: the resolved features, notes about features it added automatically, and the files it wrote. Tell the user about any auto-added feature. Use `--dry-run` to preview the file list without writing anything.

## 3. Verify the build

Run these from the generated directory:

```bash
sbt -batch -Dsbt.supershell=false "scalafmtAll; compile; test; client/fastLinkJS"
```

`scalafmtAll` comes first on purpose. The templates' conditional lines leave trailing commas and column alignment that depend on the feature combination, and formatting once makes the project clean from its first commit.

A first run downloads dependencies, which takes a few minutes, so give the command a long timeout (10 min) or run it in the background. If `sbt` isn't installed, say so and give the install hint (`brew install sbt`, or https://www.scala-sbt.org/download). Don't hand back a project without saying whether it compiled.

If it fails, read the first `[error]`. The likely causes are a version that was bumped and no longer resolves (see "Versions" below), a JDK older than 21, or no network. Fix it in the generated project, and if the fault is in the template itself, tell the user so the skill can be corrected.

Then run `git init` in the new directory (don't commit unless asked). `./init.sh` needs `bun` and `scala-cli`. It generates `scripts-managed/` and installs node modules. Run it if both tools are available. Otherwise list them as prerequisites.

## 4. Hand over

Keep the summary short and concrete:

- the features you generated, plus any that were added automatically and why
- the module layout (the generated README has a tree, so point to it)
- how to run it: `./init.sh` once, then the three dev scripts (`serverRun.sh`, `npmDev.sh`, `fastLink.sh`), or the "Start dev environment" task when the folder is opened in VS Code. With `magnum`, start the database with `docker compose up -d` first. The app is at http://localhost:5173 and the API docs at http://localhost:8080/docs
- whether `sbt compile`/`test` passed

The generated `AGENTS.md` explains how to add endpoints, tables and pages in this project's conventions. Mention it, because the user's next request is usually "now add X".

## Requests the features don't cover

The feature list is not exhaustive. If the user asks for something it doesn't cover (Doobie or Quill instead of Magnum, Kafka, a different UI library, Mill instead of sbt...), generate the closest base with the generator. Then make the extra changes by hand, following the conventions in the generated `AGENTS.md`: put dependencies in `project/Dependencies.scala` and expose services as layers in their companion objects. Compile again afterwards. Tell the user which parts came from the template and which you wrote, so they know what has been tested less.

## Versions

Versions are pinned in `assets/versions.json` to a set known to compile together (Scala 3.10, Scala.js 1.23, ZIO 2.1, Tapir 1.14, Laminar 17.2...). Keep them unless the user asks for the newest. In that case run:

```bash
python3 <skill-dir>/scripts/check_versions.py --write /tmp/versions.json
python3 <skill-dir>/scripts/generate.py ... --versions /tmp/versions.json
```

Then compile. Libraries from the same family have to move together: `laminar` with `webawesome-laminar`/`laminar-form-derivation`, and `zio` with `zio-tapir-*`/`zio-magnum`. If the newest combination doesn't compile, go back to the pinned file and say so.

## Reference

- `references/features.md`: what each feature generates, file by file, and how features interact. Read it when the user asks what a feature includes, or when you're changing a generated project.
- `references/template-language.md`: the template directives (`@when`, `@if`, placeholders). Read it only to change or extend the templates themselves.
