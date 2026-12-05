# Releasing Scala EE Validation

For the owner: the steps that publish a release to Maven Central. They follow Scala EE Reflection's
(`docs/guide/release.md` there) and the owner's other repositories under `com.anjunar`. Nothing in the build publishes
by itself, and nothing here runs without the owner's credentials and key. No session signs, uploads, tags or pushes.

The owner's plan (2026-12-05): the Scala EE family is published to Maven Central **together, once every member is at
1.0**. Until then Reflection 1.0.0, Property 1.0.0-SNAPSHOT and CDI 1.0.0-SNAPSHOT come from the local Ivy repository.

## 1. What 1.0 contains

The owner decided on 2026-12-05 that 1.0 holds what phases V1 to V5 built (17.1): the core, `-time`, `-extras`,
`-property`, `-cdi`, the build check and the sbt plugin.

## 2. What the build has

| Item | Where |
|---|---|
| One version for every published artifact: a snapshot between releases; a release commit sets the release version and is tagged `v<version>`, the commit after it the next snapshot | `version.sbt` |
| The published artifacts: `scala-ee-validation`, `scala-ee-validation-time`, `scala-ee-validation-extras`, `scala-ee-validation-property` and `scala-ee-validation-cdi` for the JVM and
Scala.js, `scala-ee-validation-check` and `sbt-scala-ee-validation` | `publishedProjects` in `build.sbt` |
| One command for all of them | `publishAllLocal` (into the local Ivy repository) and `publishAllSigned` (signed, into `target/sona-staging`) |
| POM metadata: description, home page, SCM (`https://github.com/anjunar/scala-ee-validation`), developer (`anjunar`, no e-mail address), `versionScheme := "early-semver"`, no repositories | `build.sbt`, `ThisBuild / ...` |
| The licences: the project is MIT, the owner's choice for every member of the family (2026-12-05); what is ported from Hibernate Validator stays under the Apache License 2.0, as `NOTICE.md` lists it; the POMs name both | `LICENSE`, `LICENSE-APACHE-2.0`, `NOTICE.md`, `ThisBuild / licenses` |
| Signing: `sbt-pgp` 2.4.0 with the GnuPG of `GPG_COMMAND`, else `C:/Program Files/GnuPG/bin/gpg.exe`, else `gpg` | `project/plugins.sbt`, `build.sbt` |
| Staging: `publishTo` is sbt's `localStaging` (`target/sona-staging`) for releases, Central's snapshot repository for snapshots | `build.sbt` |
| The upload: zips `target/sona-staging`, uploads it to the Central Portal API, waits for its state; refuses snapshots and a checkout other than the clean tag `v<version>` | `scripts/publish-central.ps1`, ported from Reflection |

What the owner already has for Reflection serves here as well: the verified namespace `com.anjunar` in the Central
Portal, the Portal user token (`SONATYPE_CENTRAL_USERNAME` and `SONATYPE_CENTRAL_PASSWORD`, or
`~/.sbt/sonatype_central_credentials`; never committed, the repository is public) and the GPG key.

## 3. Before the release

1. Reflection 1.0.0, Property 1.0.0 and CDI 1.0.0 on Maven Central, published by the owner with the rest of the family;
   `propertyV` and `cdiV` in `build.sbt` set to `1.0.0` instead of the snapshots.
2. The README's checks green: the conformance suite on the JVM, on Node.js and as a native image, V4's and V5's suites on
   the JVM and on Node.js, `forbiddenApiScan`, `plugin/scripted`.

## 4. Releasing 1.0.0

**The release commit**, on `master`, when the owner asks for it:

1. `version.sbt`: `ThisBuild / version := "1.0.0"`; `CHANGELOG.md`'s heading `1.0.0` with the date.
2. Commit as "Release 1.0.0" and tag that commit `v1.0.0` (annotated).
3. The next commit sets `version.sbt` to the next snapshot (`1.0.1-SNAPSHOT` or `1.1.0-SNAPSHOT`).

**Publishing** (the owner), from PowerShell and a clean checkout of the tag:

```powershell
git checkout v1.0.0
```

```powershell
sbt --server -batch "clean; publishAllSigned"
```

Inspect `target/sona-staging` (every artifact with `.jar`, `-sources.jar`, `-javadoc.jar`, `.pom` and an `.asc` per
file; the POM with both licences, SCM and developer), then

```powershell
pwsh -File scripts/publish-central.ps1 -SkipPublishSigned -PublishingType USER_MANAGED
```

and publish the deployment in the Portal's web interface. Central may stay in PUBLISHING longer than the script polls;
a timeout is not a failed release, so check the deployment's state and never upload twice.
