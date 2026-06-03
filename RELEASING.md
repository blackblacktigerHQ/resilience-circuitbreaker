# Releasing to Maven Central

Artifacts publish under **`com.blackblacktiger`** via the [Central Publisher Portal](https://central.sonatype.com/).

## Prerequisites

1. **Verified namespace** — `com.blackblacktiger` must show as verified on the Central Portal.
2. **User token** — generate a token on the portal (Settings → User Token).
3. **GPG key** — create a signing key and publish the public key to a keyserver (for example `keyserver.ubuntu.com`).
4. **GitHub secrets** (for CI release workflow):

   | Secret | Purpose |
   |--------|---------|
   | `CENTRAL_USERNAME` | Portal token username |
   | `CENTRAL_PASSWORD` | Portal token password |
   | `GPG_PRIVATE_KEY` | ASCII-armored private key |
   | `GPG_PASSPHRASE` | Key passphrase |

## Local `~/.m2/settings.xml`

```xml
<settings>
  <servers>
    <server>
      <id>central</id>
      <username><!-- portal token username --></username>
      <password><!-- portal token password --></password>
    </server>
  </servers>
</settings>
```

The server `id` must match `publishingServerId` in the parent POM (`central`).

## Release checklist

1. All tests pass: `mvn clean verify`
2. Update `CHANGELOG.md` — set the release date and move items out of `[Unreleased]`
3. Bump version to a release (no `-SNAPSHOT`):

   ```bash
   mvn versions:set -DnewVersion=0.1.1 -DgenerateBackupPoms=false
   ```

4. Commit: `Release 0.1.1`
5. Tag and push:

   ```bash
   git tag -a v0.1.1 -m "Release 0.1.1"
   git push origin v0.1.1
   ```

6. CI (`.github/workflows/release.yml`) publishes on tag push, or publish locally:

   ```bash
   mvn -B -P release clean deploy -pl '!examples/spring-boot-example,!coverage' -am
   ```

7. Create a [GitHub Release](https://github.com/blackblacktigerHQ/resilience-circuitbreaker/releases) from the tag with notes from `CHANGELOG.md`.

8. Bump to the next snapshot:

   ```bash
   mvn versions:set -DnewVersion=0.1.2-SNAPSHOT -DgenerateBackupPoms=false
   git commit -am "Prepare next development version 0.1.2-SNAPSHOT"
   ```

## Published artifacts

These modules deploy to Maven Central (the parent aggregator and example are skipped):

- `resilience-circuitbreaker-core`
- `resilience-circuitbreaker-redis`
- `resilience-circuitbreaker-spring`
- `resilience-circuitbreaker-spring-boot-starter`

Each release includes main JAR, `-sources.jar`, `-javadoc.jar`, and GPG signatures.

## Troubleshooting

- **Validation failed (signature)** — ensure the public GPG key is published and propagated (can take up to an hour).
- **Namespace not allowed** — confirm the POM `groupId` matches the verified namespace exactly.
- **SNAPSHOT on tag** — the release workflow refuses to publish if the POM still ends in `-SNAPSHOT`.
