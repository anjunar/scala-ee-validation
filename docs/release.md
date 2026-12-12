# Releasing Scala EE Validation

For the owner: the steps that publish a release to Maven Central. They follow Scala EE Reflection's
(`docs/guide/release.md` there) and the owner's other repositories under `com.anjunar`. Nothing in the build publishes
by itself, and nothing here runs without the owner's credentials and key. No session signs, uploads, tags or pushes.

The owner's plan (2026-12-05): the Scala EE family is published to Maven Central **together, once every member is at
1.0**. Until then Reflection 1.0.1-SNAPSHOT, Property 1.0.0-SNAPSHOT and CDI 1.0.0-SNAPSHOT come from the local Ivy
repository.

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
| The compatibility baselines (1.0.0) and their check, MiMa and TASTy-MiMa of the libraries and the plugin; a CI job (2026-12-08) | `project/compatibility-baselines.txt`, `scripts/verify-compatibility.sh`, [compatibility.md](compatibility.md) |
| CI on Linux and Windows: the suites, the scan, the scripted tests, the native image; it resolves the siblings from Maven Central only, so it passes once the family is published (section 3) | `.github/workflows/ci.yml` |

What the owner already has for Reflection serves here as well: the verified namespace `com.anjunar` in the Central
Portal, the Portal user token (`SONATYPE_CENTRAL_USERNAME` and `SONATYPE_CENTRAL_PASSWORD`, or
`~/.sbt/sonatype_central_credentials`; never committed, the repository is public) and the GPG key.

## 3. Before the release

1. Reflection 1.0.1, Property 1.0.0 and CDI 1.0.0 on Maven Central, published by the owner with the rest of the family;
   `propertyV` and `cdiV` in `build.sbt` set to `1.0.0` instead of the snapshots. Reflection's fix after its tag
   (`0f3c37d`) is released as Reflection 1.0.1 together with 1.0.0 (decided by the owner on 2026-12-08), and every
   member of the family moves to 1.0.1 at once, so that no application mixes two Reflection releases. **Done on
   2026-12-08 against the snapshot:** `reflectionV` in `build.sbt` and the plug-in in `project/plugins.sbt` name
   `1.0.1-SNAPSHOT` (Reflection `510ca35` in the local Ivy repository), the checks of item 2 passed on it against
   Property and CDI republished on it, and `publishAllLocal` published the snapshot again. Left for the release: once
   Reflection's release commit sets 1.0.1, both drop `-SNAPSHOT` (no other change).
2. The README's checks green: the conformance suite on the JVM, on Node.js and as a native image, V4's and V5's suites on
   the JVM and on Node.js, `forbiddenApiScan`, `plugin/scripted`.
3. `scripts/verify-compatibility.sh` green (against the last commit: "no released baseline yet").

## 4. Releasing 1.0.0

**The release commit**, on `master`, when the owner asks for it:

1. `version.sbt`: `ThisBuild / version := "1.0.0"`; `CHANGELOG.md`'s heading `1.0.0` with the date.
2. Commit as "Release 1.0.0" and tag that commit `v1.0.0` (annotated). From then on the compatibility check builds its
   baseline from this tag.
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

## 5. Later releases

* Patch or minor: the same steps; `scripts/verify-compatibility.sh` must pass against every baseline, or the release is
  a major one ([compatibility.md](compatibility.md)). Once published, its version is added to
  `project/compatibility-baselines.txt`.
* Major: the list in `project/compatibility-baselines.txt` is replaced with the new major's first release once it is
  published.
* `CHANGELOG.md` gets a section per release before the tag.

## 1.1.0, released on 2026-12-13

The twelve members of the family were published together, on the owner's word: in a release clone the branch `1.1.x`,
the release commit and the tag `v1.1.0`, the signed bundle from that tag, the upload as `USER_MANAGED`, and the Portal's
release of each member after the ones it depends on. Every sibling and plug-in is named at 1.1.0. `1.1.x` goes on as
1.1.1-SNAPSHOT and `master` as 1.2.0-SNAPSHOT, both on the siblings' releases from Maven Central; `project/compatibility-baselines.txt` lists 1.1.0 from here on.
