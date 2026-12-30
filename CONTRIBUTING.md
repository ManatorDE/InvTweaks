# Contributing

## Building

You need JDK 17 or newer and Maven.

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

## Exceptions

- `config/pmd-baseline.properties` and `config/cpd-baseline.properties` list findings from before the checks existed, mainly the sorting code that `SortCMD` and `InvCloseEvent` both contain. They were left alone so that introducing the checks did not change the plugin's behavior. Remove a line once its code is cleaned up, and do not add new ones.
- There are no end-to-end tests on a real server. The integration tests load the plugin into a server simulated by MockBukkit.

## Releasing

Versions follow `major.minor.patch`: major for breaking changes, minor for larger updates with new features, patch for hotfixes and small additions.

1. Raise the version in `pom.xml` through a pull request. `plugin.yml` takes it from there.
2. Start the **Release** workflow on `main` under *Actions*. It repeats all checks and then creates a draft release with the tested jar.
3. Review the draft and publish it.
