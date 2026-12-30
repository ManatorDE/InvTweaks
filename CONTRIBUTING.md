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

## End-to-end tests

The tests in `e2e` install the plugin on a real Paper server and use it with a simulated player. They need Node.js 22 or newer and accept the [Minecraft EULA](https://aka.ms/MinecraftEULA) for the test server.

```
cd e2e
npm ci
SERVER_JAR=paper.jar PLUGIN_JAR=../target/InvTweaks-<version>.jar PLAYER_VERSION=<Minecraft version> npm test
```

CI runs them on several Minecraft versions. Spigot and Folia are not covered.

## Publishing a version

**Merging a new version into `main` publishes it.** As soon as all checks succeed, GitHub Actions uploads it to CurseForge and Modrinth, announces it on Discord and updates dev.manator.org.

Versions follow `major.minor.patch`: major for breaking changes, minor for larger updates with new features, patch for hotfixes and small additions.

1. Raise the version in `pom.xml`. `plugin.yml` takes it from there.
2. Add a section `## <version>` to `CHANGELOG.md`. It is published as the changelog.
3. For new Minecraft versions, extend `GAME_VERSIONS` and the versions of the `e2e` job in `.github/workflows/ci.yml`.
4. If features or commands changed, update `website/invtweaks.json`. It is the entry on dev.manator.org.
5. Merge into `main`.

A version published on CurseForge gets the Git tag `v<version>`. Versions that a site already has are not published there again, so merges without a new version publish nothing.

The repository secrets `CURSEFORGE_TOKEN` and `MODRINTH_TOKEN` are required. Without `DISCORD_WEBHOOK_URL` or `MINECRAFT_RELEASE_TOKEN`, only that step is skipped.
