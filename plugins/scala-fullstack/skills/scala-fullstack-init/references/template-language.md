# Template language (for maintainers)

Templates live in `assets/template/`, mirroring the generated project. `scripts/generate.py` walks the tree and renders every file.

## Paths

- `__pkg__` in a path becomes the package path (`com/acme/todo`).
- `__projectId__` becomes the kebab-case project id.
- `.png .jpg .ico .glb .woff*` are copied verbatim. Everything else is rendered as text.

## Directives

A directive sits on its own line, behind any of the comment markers `//`, `#`, `--`, `<!-- -->`. Use whichever suits the file. Directive lines are removed from the output.

| Directive | Meaning |
|---|---|
| `@when EXPR` | First line only: the file is generated only if `EXPR` holds |
| `@if EXPR` / `@elif EXPR` / `@else` / `@end` | Line blocks, can be nested |

`EXPR` uses flags combined with `&&`, `||`, `!` and parentheses. The flags are the feature ids (`laminar ui5 webawesome tapir magnum auth otel docker threejs`) plus derived ones:

- `components` = `ui5 || webawesome`
- `forms` = `auth || components`
- `backendDomain` = `magnum || auth`
- `todo` = `magnum && !auth` (the Todo example)

Unknown flags are an error, so typos are caught.

## Placeholders

`{{name}}`, `{{projectId}}`, `{{dbName}}`, `{{package}}`, `{{packagePath}}`, `{{organization}}`, `{{v.<key>}}` (maven section of `versions.json`), `{{npm.<key>}}`, `{{o.<key>}}` (other section). Unknown placeholders are an error.

## Post-processing

- Runs of blank lines left by removed blocks are collapsed to one.
- `.json` files: trailing commas before `}`/`]` are removed, then the JSON is validated. This lets conditional lines in `package.json` / `tasks.json` all end with a comma.
- Scala and sbt files accept trailing commas before a closing `)` on its own line, so conditional argument lines can end with `,` too.
- Files that render empty are skipped, except `.gitkeep`.
- `*.sh` / `*.sc` are made executable.

## Adding a feature

1. Add it to `FEATURES` in `scripts/generate.py` (requires / conflicts / description), plus aliases.
2. Add versions to `assets/versions.json` (with `coord` / `package` so `check_versions.py` can track them).
3. Add `@when` files and `@if` blocks in the templates. Search for an existing flag (e.g. `otel`) to see every place a feature touches: build, dependencies, Main, Server, README, AGENTS.md.
4. Update the table in `SKILL.md` and `references/features.md`.
5. Generate and compile a few combinations including the new flag: `sbt "compile; test; client/fastLinkJS"`.
