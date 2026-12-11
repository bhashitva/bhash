# Self-hosted Bhash playground — Hostinger VPS pilot

[हिन्दी संस्करण](README-hi.md)

Reference deployment profile: **Ubuntu 24.04 / AMD64 VPS, 2 vCPUs, 8 GB RAM,
100 GB NVMe**. The initial provisioning procedure below is for a new installation.
For an existing installation, use the verified image updater described under
[release identity and automatic updates](#release-identity-and-automatic-updates).
Inspect the running configuration and preserve other applications and DNS records.

## Compiler release

The Playground uses the verified published compiler selected by the
[standalone compiler catalog](../../DOWNLOADS.md#standalone-compiler). Its CLI
link is generated from that catalog. The public `/version.json` reports the
actual compiler version and JAR SHA-256; compare it with the compiler release
provenance after deployment. Use the JVM, .NET or native target for applications
that listen for incoming HTTP or WebSocket connections.

## Components

<a id="कीवर्ड-चुनकर-लिखें-keyword-picker"></a>

### Keyword picker

Open **शब्द चुनें · Keywords** above the editor to display frequently used keyword buttons. Use **समूह · Category** for all words or one topic. Search in Hindi or English, such as `यदि`, `if` or `function`. Buttons show the English meaning; focus or hover displays a short Hindi description below. Clicking inserts the keyword at the cursor or replaces selected text. Complete the expression, parentheses and block in the editor. Undo reverses insertion. Selection collapses the list and returns the cursor to the editor. Picking a keyword does not execute the program. The heading or Escape also collapses the list.

The picker uses the same grammar-generated keyword list as highlighting and
completion, including contextual `विकल्पसमूह` and `मिलान`. Its controls work
with mouse, touch, or keyboard, and remain available while editing offline.

<a id="मानक-संहिता-खोजें-library-lookup"></a>

### Library lookup

Open **संहिता · Library** above the editor. Search by Hindi name or English meaning, such as `पाठ्य`, `split`, `math` or `database`. Select a type/member on the left. The right shows constructors, functions, overloads, parameters, result type, Hindi descriptions and related code excerpts. Small phones open details in a separate view; **खोज के नतीजे** returns to results.

**कॉल / नाम डालें** inserts the selected API at the cursor. Arguments and generic types are placeholders; replace them and use Tab to advance. Replace `वस्तु` in instance methods with your variable. Static calls use the full `मानक` name, so no separate import is necessary. Selection does not execute the program. Undo, Escape and an explicit close button are available.

Search covers the entire standard library. File, database, server and compression host facilities are not fully available in Playground; read target limits in the descriptions. Signatures use the default legacy profile; type notes describe strict null-safety differences. Reference data and code excerpts are cached with the editor. Let the cache finish on first opening, then reload; offline search is available afterward. External full-guide links need internet access.

The offline catalog is generated from the compiler's public declarations and
the existing Hindi reference data/pages, including inherited members and public
compression enums. After changing the library or its reference, run:

```sh
python scripts/build_library_reference.py
python scripts/build_playground_library.py
```

CI checks the committed `playground/public/library.json` against the compiler.
The frontend build itself remains Node-only and needs no Java introspection.

### Runtime and editor components

- CodeMirror mobile-friendly editor, keyword completion/snippets generated from
  the ANTLR grammar, statement/full-program modes and four starter examples.
- Local draft saving, download/upload, source-in-fragment sharing, cached offline
  editing and a home-screen manifest. Compilation requires a connection.
- Java HTTP API; one compilation child process and up to four queued jobs.
- Java 17 + .NET 10 + wasm-tools are installed in the container image.
- The non-root runtime has a private writable XDG runtime directory and data
  directory for current .NET named synchronization and NuGet migration state.
- SDK dependencies are warmed during image build. Runtime compilation uses only
  local packages, with outbound networking disabled for the compiler container.
- Caddy serves HTTPS at `play.bhashitva.org` and isolates artifacts at
  `run.bhashitva.org`. The Docker socket is not mounted into either container.

Programs execute on the visitor's browser, not the VPS. There is no arbitrary
shell, SDK project, native assembly or package-upload endpoint. The first version
accepts one Bhash source file per submission; imports from other source files and
external dependencies are not accepted through this API. The standalone compiler
retains multi-file support.

## Resource settings for this VPS

| Resource | Pilot setting |
| --- | --- |
| Compiler service CPU | 1.5 vCPU ceiling |
| Compiler service memory | 5 GiB ceiling, including scratch tmpfs |
| Compiler process Java heap | 512 MiB |
| HTTP parent Java heap | 256 MiB |
| Gateway | 0.25 vCPU / 256 MiB ceiling |
| Concurrent / waiting builds | 1 / 4 |
| Build deadline | 180 seconds; child-process tree is terminated |
| Source size | 32,768 UTF-16 code units; 512 KiB encoded request ceiling |
| Anonymous submissions | 10 per client IP per minute |
| Completed cache | At most 8 jobs; expires after an idle hour |
| Maximum bundle | 128 MiB; completed artifact cache is bounded to roughly 1 GiB |
| SDK package cache | Persistent, warmed from the image on version changes |
| Scratch filesystem | 2 GiB tmpfs; cleared on container recreation |
| Browser execution | 15 seconds of running time; live input pauses the timer; Stop ends the run |
| Browser initialization | 90 seconds, allowing a slower first runtime download |
| Browser output / errors | 65,536 / 8,192 UTF-16 code units |

The limits are pilot defaults, not a throughput guarantee. Memory pressure in a
visitor's browser remains subject to that device/browser; a worker is not a
per-program browser memory quota. Anonymous public access can still exhaust the
available queue. Measure real workload and increase capacity only when needed.

## Information needed before provisioning

Identify the intended VPS and its public IPv4 address, then verify console/
SSH access. Do not assume that an existing server is unused. Verify actual free
disk/RAM, OS updates, existing listeners, and firewall rules before any change. Keep working SSH access when
adding HTTPS rules. Do not recreate the OS or reset the DNS zone.

The Hostinger account/VPS must be identified from an authenticated list before
using management tools. Server installation, firewall changes and DNS changes
need the applicable user confirmation. This repository does not contain credentials.

## Initial deployment procedure

The operator/automation performing the deployment should:

1. Verify the VPS inventory, available space and existing firewall. Install Docker
   Engine and Compose from Docker's official Ubuntu instructions if absent.
2. Check out a reviewed Bhash commit. Copy `deploy/playground/env.example` to
   the checkout root `.env`; set domain names and ACME contact. `.env` is ignored.
3. Build the image. This downloads SDK/workload/reference packages once and can
   take several minutes on two cores. The persistent data volume is initialized
   with the non-root application UID 10001.
4. Add A records `play` and `run` pointing at the VPS public IPv4. Only add AAAA
   records if IPv6 is configured and reachable. Keep the other domain records.
5. Permit incoming TCP 80/443 while retaining the existing SSH management rule.
   UDP 443 is optional for HTTP/3. The API port 8080 is private and is not published.
6. Start the Compose stack, wait for the application health check and HTTPS
   issuance, and run the acceptance checks below.

Reference Compose commands, run by the deployment operator from the checkout:

```sh
cp deploy/playground/env.example .env
# Review .env before startup.
docker compose build
docker compose up -d
docker compose ps
docker compose logs --tail=100 service gateway
```

Hostinger Docker Manager can monitor the resulting project. Do not assume
"Compose from URL" downloads every build-context file and bind-mounted config;
the source-build procedure uses a full checkout. Published Playground releases
provide prebuilt images; use the verified updater below for ongoing deployments.

## Acceptance checks

- Both domains resolve to this VPS and have valid HTTPS.
- The editor loads at `play` and artifact paths are blocked on that origin.
- The `run` origin serves only compiled artifacts, not the editor or API.
- Hello World executes, factorial reads ५ and prints १२०, and records/enums work.
- A typo produces source diagnostics adjusted to the editor's statement lines.
- Stop terminates a running infinite loop; a print loop hits the output ceiling.
- A 390-pixel viewport has no horizontal page scrolling; toolbar insertion works.
- Drafts survive refresh; offline refresh permits editing but disables Run.
- A queued request is rejected politely when full; excessive submissions return 429.
- Containers restart after a VPS reboot; certificates and package caches persist.

CI tests HTTP behavior on Windows/Linux, executes actual WebAssembly through the
playground in Chromium, and builds/runs the rootless offline container. Actual
Hostinger provisioning, DNS propagation and TLS issuance require the real VPS
and are not verified by a local preview or CI.

## Updating and rollback

Use the verified image updater below for published compiler releases. Rebuild
from a reviewed commit for local development or an initial source deployment.
The compiler JAR digest is part of cache identity. The entrypoint refreshes package
dependencies when the SDK/compiler version changes. Runtime packages are copied from the image;
there is no runtime package-download path.

The Compose named volumes hold TLS material and NuGet caches. Restarting the
service clears transient jobs/artifacts; source-sharing links still work because
they embed source rather than a job ID. Keep the previous image/checkout for
rollback and retain volumes. Monitor disk space, health status, build failures and
queue pressure. The build endpoint does not log submitted source; source/work
files are removed after compilation. Compiled artifacts can contain program
strings and are accessible to anyone who has their temporary URL.

## Local development

```sh
mvn clean package -DskipTests
npm ci --prefix playground
npm run build --prefix playground
java -cp target/bhash-compiler-0.1.0-SNAPSHOT.jar dev.bhash.playground.PlaygroundServer
```

Use `http://localhost:8080` for the editor and `http://127.0.0.1:8080` for
execution; these are intentionally different origins. Java/.NET SDK/workload
are required on the development machine. `BHASH_WASM_OFFLINE=true` is optional
for a machine whose matching dependencies were restored already.

API requests are form encoded with `source` and `mode` (`scratch` or `program`),
require the configured editor `Origin` and `X-Bhash-Playground: 1`, and return
an asynchronous job. The UI polls `/api/jobs/<opaque-id>`. The service accepts
no arbitrary output path, project file, command line or compiler flags.

## Prepared browser runtime

The image now prepares an immutable browser host once. Public submissions compile
only the changing program and reuse versioned runtime URLs on the execution
origin. See [browser host operation, isolation and profiling](../../docs/browser-host.md).

Before replacing an existing deployment, inspect the effective Compose
configuration with every active override file. An override can pin an older
image, replace the build context, or mount an older frontend over the image's
files. Back up the base configuration, overrides and actual mounted gateway
configuration together, and retain the previous image and persistent volumes.

After activation, verify the running container's image, source-revision label
and `BHASH_BROWSER_HOST` value in addition to health. Check the public frontend,
including its existing community links, rather than only files inside the
image. Check the configuration actually mounted into the gateway: a versioned
`/browser-host/` asset must succeed on the execution origin with immutable cache
headers and remain blocked on the editor origin. Preserve existing analytics
and other gateway rules. A successful health check alone does not prove that
the new image, frontend or routing rules are active.

The [live before/after comparison](../../benchmarks/playground-profiling/after-prebuilt/report.md)
records both the changed-source improvement and the cached-run/startup tradeoff.

Python-enabled submissions use the visitor's Pyodide worker, with NumPy preloaded.
The browser needs access to the pinned CDN path in the execution origin's CSP;
compiler-container networking remains disabled. See [browser Python](../../docs/python-wrappers.en.md#browser-execution).

## Release identity and automatic updates

The CLI link is generated from the compiler section of `DOWNLOADS.md`; it is not
an independently maintained version label. Every production image serves
`/version.json` with `compilerVersion`, `compilerSha256`, `playgroundVersion`
and `playgroundRevision`. Image construction calculates the hash from the actual
JAR, and startup refuses a JAR/frontend metadata mismatch. Verify the public hash
against the compiler release's `release-info.json`, not just its displayed label.
Service-worker cache names also change with the built editor assets.

Frontend fixes can ship independently: for example, Playground 0.33.1 uses the unmodified
published compiler 0.33.0. `playground-update.yml` downloads and verifies the
published compiler, tests the rootless image and real browser execution, and
publishes a separate immutable Playground release. The compiler release builder
continues to package a matching Playground image for each new compiler version.
Both builders check the public version metadata and compiler labels.

The reviewed VPS installation uses `scripts/deploy_playground.py` with the
`bhash-playground-update.timer` and service in this directory. Every 15 minutes
it checks the latest stable compiler and matching public Playground release,
verifies the archive SHA-256 and the JAR inside the image, and replaces only the
Playground service. It verifies public health, version metadata, CLI labels and
a real compilation before accepting the deployment. Failure restores the previous
image and exact override configuration. Existing gateway settings, volumes and
rollback images are retained. Missing releases, checksum mismatches and compiler
downgrades fail before replacing the service. Public downloads require no stored
GitHub or Hostinger credentials on the server.

`channel.json` selects the current frontend-only patch for its stated compiler.
It does not pin later compiler versions: after compiler 0.34.0 is published, the
updater automatically selects `playground-0.34.0` instead of 0.33.1. Change the
channel only for a separately reviewed frontend patch; release assets remain
immutable. The publisher records actual publication times in the download catalog
and synchronizes both book editions. Successful publication refreshes the docs
website through the existing documentation export workflow.

Before installing the timer, inspect the effective Compose configuration and
record the actual project directory, service name and every active Compose file
in `/etc/bhash/playground-deploy.json`. Do not guess these paths or remove other
applications' overrides. Remove an obsolete frontend bind mount only after
backing up its configuration; it can otherwise hide the new image's web files.
Start from [the configuration template](deploy-config.example.json), review its
paths against the running installation, and install the reviewed file below.
The generated `playground-release.override.json` is appended last and pins the
verified local image ID. The configuration file must be root-owned and mode 600.

```sh
sudo install -Dm600 deploy/playground/deploy-config.example.json /etc/bhash/playground-deploy.json
sudo install -Dm755 scripts/deploy_playground.py /opt/bhash/operator/deploy_playground.py
sudo install -Dm644 deploy/playground/bhash-playground-update.service /etc/systemd/system/bhash-playground-update.service
sudo install -Dm644 deploy/playground/bhash-playground-update.timer /etc/systemd/system/bhash-playground-update.timer
sudo systemctl daemon-reload
sudo systemctl start bhash-playground-update.service
sudo systemctl enable --now bhash-playground-update.timer
sudo systemctl status bhash-playground-update.timer --no-pager
```

The updater requires at least 12 GiB free on both the temporary-download and
Docker storage filesystems before downloading an image. Insufficient space leaves
the current service running.

The timer is enabled only after the first deployment and browser checks pass.
Inspect `journalctl -u bhash-playground-update.service` for subsequent deployments.
