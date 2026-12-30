# Contributing

## Building

You need JDK 21 or newer and Maven.

```
mvn verify
```

This compiles the plugin, runs the tests and all quality checks, and writes the jar to `target/`. The coverage report is in `target/site/jacoco/index.html`.

## Rules

- Changes reach `main` only through pull requests with green checks.
- New features and bug fixes come with tests in the same pull request.
- At least 90 % of the lines and 80 % of the branches must be covered.
- No unused and no duplicated code. PMD and CPD check this.
- CI also runs CodeQL, scans the history for secrets and rejects dependencies with known vulnerabilities of high severity or above.
- CodeQL, the tests on Java 25 and the end-to-end tests are skipped if a pull request only changes documentation, and after a merge if the pull request already passed with the same files and nothing gets published.

## End-to-end tests

The tests in `e2e` install the plugin on a real Paper server and use it with a simulated player. They need Node.js 22 or newer and accept the [Minecraft EULA](https://aka.ms/MinecraftEULA) for the test server.

```
cd e2e
npm ci
SERVER_JAR=paper.jar PLUGIN_JAR=../target/InvTweaks-<version>.jar PLAYER_VERSION=<Minecraft version> npm test
```

CI runs them on several Minecraft versions. Spigot and Folia are not covered.

## Publishing a version

**Merging into one of these branches publishes.** All checks run again before that. If one of them fails, nothing is published.

| Branch | Channel | Published version |
|---|---|---|
| `main` | Stable | `1.0.0`, the version from `pom.xml` |
| `beta` | Beta | `1.0.0-beta.1`, `1.0.0-beta.2` and so on |
| `alpha` | Alpha | `1.0.0-alpha.1`, `1.0.0-alpha.2` and so on |

The version in `pom.xml` stays the same on all branches, the pipeline adds the rest itself. Alpha and beta are optional.

Versions follow `major.minor.patch`: major for breaking changes, minor for larger updates with new features, patch for hotfixes and small additions.

1. Raise the version in `pom.xml`, once for each stable version. `plugin.yml` takes it from there.
2. Add a section `## <version>` to `CHANGELOG.md`. Alpha and beta versions use the same section, so keep it up to date.
3. For new Minecraft versions, extend `.github/builds.json` and the versions of the `e2e` job in `.github/workflows/ci.yml`.
4. If features or commands changed, update `website/invtweaks.json`. It is the entry on dev.manator.org.
5. For alpha and beta, describe the known risks in `.github/discord/known-risks.md`. They are part of the message on Discord. The texts of the messages are in the same folder.
6. Merge into `alpha`, `beta` or `main`.

The pipeline uploads the version to CurseForge and Modrinth, announces it on Discord and updates dev.manator.org. A new alpha or beta replaces the message of the previous one on Discord. A version published on CurseForge gets the Git tag `v<version>`. Don't delete these tags, because the pipeline finds the next number with them.

Nothing is published if the version is already published as stable, or if `alpha` or `beta` only got changes to tests, workflows or documentation.

The repository secrets `CURSEFORGE_TOKEN` and `MODRINTH_TOKEN` are required. Without `DISCORD_WEBHOOK_URL` or `MINECRAFT_RELEASE_TOKEN`, only that step is skipped.
