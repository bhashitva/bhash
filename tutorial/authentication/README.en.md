<a id="प्रमाणीकरण-और-सत्र-authentication-and-sessions"></a>

# Authentication and sessions

[हिन्दी संस्करण](README.md)

**Authentication** identifies the account making a request. **Authorization** then decides whether that account may perform the operation. A correct password does not solve both automatically: the browser needs a session cookie, the server must check session age/permissions, and state-changing requests need CSRF protection. This chapter combines those parts.

First run the complete [secure notes application](../../examples/auth-sessions/README.en.md), with SQLite accounts, login/logout, separate notes for two accounts and an administrator route. Then read the smaller reference examples below.

<a id="चलाने-योग्य-संदर्भ-runnable-references"></a>

## Runnable references

Build the compiler from the repository root, then choose a target:

```sh
mvn clean package -DskipTests
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/authentication/examples/01-passwords.bhash --target jvm
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/authentication/examples/02-sessions.bhash --target clr
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar run tutorial/authentication/examples/03-authorization.bhash --target native
```

Every file runs on all three desktop targets. Adjacent `.expected.txt` files describe deterministic properties; actual random tokens or clock values are not fixed. Linux native requires `libcrypto.so.3` at runtime; LLVM/C development headers belong only to the compiler toolchain, not the generated application. Windows CNG and macOS CommonCrypto ship with the OS. Server authentication on browser/WASM raises an explicit exception; this API does not create a password database in the browser.

<a id="कूटशब्द-हैश-password-hashing"></a>

## Password hashing

**Hash password** — pass the actual password to `कूटशब्द.हैशबनाओ(कूटशब्द: पाठ) → पाठ`. Each call generates a fresh १६-byte salt and a ३२-byte PBKDF2-HMAC-SHA-256 result. ६००,००० iterations increase guessing costs. Salt is not secret; the returned text contains it, the algorithm and work factor. Store that entire text using parameterized SQL. Plain SHA-256 or seeded randomness is not a safe replacement.

**Verify password** — `कूटशब्द.जाँचो(कूटशब्द: पाठ, हैश: पाठ) → तार्किक` derives the key again and compares in constant time. Do not generate a new hash and compare text: its salt will differ. Incorrect passwords and unknown/invalid hash formats return false. Invalid password lengths throw.

These lines occur in `मुख्य` of [01-passwords.bhash](examples/01-passwords.bhash); see its imports and full setup too:

```bhash
स्थिर हैश: पाठ = कूटशब्द.हैशबनाओ("लंबा-कूटशब्द-भारत😀");
लिखो("सही कूटशब्द:",कूटशब्द.जाँचो("लंबा-कूटशब्द-भारत😀",हैश));
लिखो("गलत कूटशब्द:",कूटशब्द.जाँचो("दूसरा कूटशब्द",हैश));
```

The library accepts १–१,०२४ **UTF-8 bytes**. Example provisioning requires at least १२ Unicode code points. `भ` is one code point and three UTF-8 bytes. Passwords are not trimmed, lowercased or Unicode-normalized. Hindi, emoji, embedded NUL and passwords longer than ६४ bytes behave identically on all three targets. Bound inputs at the web form/JSON layer too.

The stored format is `$bhash$pbkdf2-sha256$600000$<salt>$<key>`, with lowercase hex salt/key. The library does not execute arbitrary iteration counts: a corrupt database record cannot demand unlimited CPU work. Log neither hashes nor plaintext. Provider failures throw rather than guessing a safe fallback.

**Algorithm choice** — OWASP generally prefers Argon2id. This initial portable API uses PBKDF2 from established crypto providers on every platform, without implementing a custom cryptographic algorithm. This is no FIPS certification claim. A future algorithm can recognize older encoded hashes and add migration on successful login.

<a id="गुप्त-टोकन-secure-tokens"></a>

## Secure tokens

**Secure random token** — `सुरक्षा.टोकन() → पाठ` returns ३२ random bytes as ६४ lowercase hex characters. This is a cryptographic random source for password salt, session IDs and CSRF. It is unrelated to `यादृच्छिक.बीज`.

**Constant-time equality** — `सुरक्षा.समान(पहला: पाठ, दूसरा: पाठ) → तार्किक` compares secret text's UTF-8 bytes in fixed time. Avoid ordinary comparisons that return early on matching content. Different lengths return false; each input is limited to ८,१९२ UTF-8 bytes. This does not replace password hashing.

**Monotonic milliseconds** — `सुरक्षाघड़ी.मिलीसेकंड() → पूर्णांक` returns a monotonically advancing clock value. Do not treat it as a calendar date or comparable time evidence across machines. The first example tests only forward progress. Do not print actual values as fixed `.expected.txt` output.

<a id="सत्र-जीवनचक्र-session-lifecycle"></a>

## Session lifecycle

**Session manager** — give `नया सत्रप्रबंधक(मूल: पाठ)` the actual public HTTPS origin, such as `https://app.example`, with no path/trailing slash. Defaults: capacity १,०२४, idle limit ३० minutes, absolute limit ८ hours. Resource-scope exit releases the sessions' GC references.

**Configurable policy** — the other constructor is `नया सत्रप्रबंधक(मूल: पाठ, क्षमता: पूर्णांक, निष्क्रियसीमा: पूर्णांक, पूर्णसीमा: पूर्णांक, घड़ी: सत्रघड़ी)`. Times are milliseconds. Capacity is १–१०,०००; the absolute limit is at most ७ days and cannot be shorter than idle. [02-sessions.bhash](examples/02-sessions.bhash) uses a small clock for deterministic expiry; never use that clock in production.

**Session clock** — the interface's `अब() → पूर्णांक` controls test time. **System session clock** — `नया वास्तविकसत्रघड़ी()` and `अब()` use the default monotonic source. A backward clock raises an exception instead of silently extending sessions.

**Create session** — `म.आरंभ(उपयोगकर्ता: पाठ, भूमिकाएँ: सूची<पाठ>) → सत्र` creates new session/CSRF identities. Use empty user and roles for an anonymous pre-login session. Supply authenticated accounts/roles only from a trusted database/identity source, never request JSON. Full capacity returns HTTP 503 instead of arbitrarily evicting a live session.

**Session identity** — `स.पहचान() → पाठ`, `स.उपयोगकर्ता() → पाठ`, `स.सीएसआरएफ() → पाठ` and `स.भूमिकाहै(भूमिका: पाठ) → तार्किक` provide ID, account, separate CSRF secret and role checks. Sessions copy the role list; later mutation of the source cannot change privileges. Never put `पहचान()` in logs/JSON/URLs. Deliver CSRF tokens in same-origin JSON to browser memory; an HttpOnly session cookie means JavaScript need not read the session ID.

**Look up session** — `म.पाओ(अनुरोध: वेबअनुरोध) → सत्र` reads the cookie ID. Unknown/expired IDs return `रिक्त`. Valid lookup refreshes idle time, not absolute lifetime. Check for null before accessing members.

**Rotate session** — call `म.बदलो(पुराना: सत्र, उपयोगकर्ता: पाठ, भूमिकाएँ: सूची<पाठ>) → सत्र` after successful credential verification. It creates a new session ID and CSRF secret; the old ID/token stop working. This is essential against session fixation. Set the new session cookie again.

**Revoke session** — `म.हटाओ(मानक: सत्र) → शून्य` removes one session. **Revoke all user sessions** — `म.उपयोगकर्ताहटाओ(उपयोगकर्ता: पाठ) → शून्य` removes sessions on every device. Use the latter when passwords or permissions change; session roles are snapshots. Deleting only the cookie does not revoke the server session.

**Purge expired sessions** — `म.साफकरो() → शून्य` removes expired entries. **Live session count** — `म.आकार() → पूर्णांक` returns the count after purging. A session expires exactly at its idle/absolute deadline.

**Dispose session manager** — `म.बंदकरो() → शून्य` releases all entries and is idempotent. Usually `संसाधन` calls it; never reuse a closed manager. See rotation, expiry and all-device revocation output in [02-sessions.expected.txt](examples/02-sessions.expected.txt).

The `सत्र` constructor is for implementation/testing; creating your own `नया सत्र` with the same ID does not make the manager accept it. Always use sessions returned by `आरंभ`/`बदलो`. `सत्रप्रविष्टि` and `प्रवेशप्रविष्टि` are library storage helpers; applications should not construct them directly.

<a id="सुरक्षित-कुकी-secure-cookies"></a>

## Secure cookies

**Issue session cookie** — `म.कुकीरखो(उत्तर: वेबउत्तर, मानक: सत्र) → शून्य` adds a cookie only for its own live stored session:

```text
__Host-bhash-session=<id>; Path=/; Secure; HttpOnly; SameSite=Lax
```

Secure requires public HTTPS, HttpOnly prevents direct JavaScript cookie access, the host-only name/Path determine scope, and SameSite=Lax adds CSRF defense. No Domain is added. This is a session-only browser cookie; real expiry follows server policy.

**Delete session cookie** — `म.कुकीमिटाओ(उत्तर: वेबउत्तर) → शून्य` sends `Max-Age=0` for the same name/path. It deletes only the browser cookie; remove the server entry too, or use the combined `समाप्त` below.

**Add secure cookie** — `कुकी.सुरक्षितजोड़ो(उत्तर: वेबउत्तर, नाम: पाठ, मानक: पाठ, आयु: पूर्णांक) → शून्य` can add another cookie with the same flags. Age in seconds: -१ session-only, ० deletion, maximum २,६७८,४०० (३१ days). This is not advice to put passwords or authorization data in cookies.

**Append response header** — `उत्तर.शीर्षजोड़ो(नाम: पाठ, मानक: पाठ) → शून्य` appends without removing the first header. Joining two Set-Cookie values with commas is incorrect. `शीर्षरखो` replaces the previous value of that name. Both prevent CRLF injection.

**Read cookie** — `कुकी.पढ़ो(अनुरोध: वेबअनुरोध, नाम: पाठ) → पाठ` returns empty text when absent. Duplicate names, even across separate Cookie headers, return HTTP 400. Names are case-sensitive. Header size/pair counts are bounded.

**Read request header values** — supply a lowercase name to `कुकी.शीर्षलो(अनुरोध: वेबअनुरोध, नाम: पाठ) → सूची<पाठ>`. It normalizes request field case and returns every value, allowing callers to detect sensitive-header ambiguity. Security policy uses this.

**Validate cookie name** — `कुकी.नामजाँचो(नाम: पाठ) → शून्य` and **Validate cookie value** — `कुकी.मानजाँचो(मानक: पाठ) → शून्य` check valid ASCII cookie syntax. Never insert `;`, CRLF, quotes or Unicode directly in values. Invalid names/values throw. Secure setters perform these checks too.

**Loopback development mode** — `सत्रप्रबंधक.स्थानीय(मूल: पाठ) → सत्रप्रबंधक` accepts only `http://127.0.0.1[:port]` or `http://localhost[:port]`. It uses the separate `bhash-local-session` name and omits Secure. This is no automatic production-constructor downgrade. Explicitly pass `--local=true` to the example application and keep a loopback listener.

<a id="अनुरोध-रक्षा-और-अनुमति-csrf-and-authorization"></a>

## CSRF and authorization

**Validate request origin** — `म.मूलजाँचो(अनुरोध: वेबअनुरोध) → शून्य` exactly checks configured Host and any present Origin. No trailing slash/path in Origin. Proxies must preserve the correct Host; X-Forwarded-* never change trust, cookie flags or authorization. Safe GET cross-site navigation is not rejected solely for Fetch Metadata; state-changing cross-site requests are rejected.

**Validate CSRF token** — `म.सीएसआरएफजाँचो(अनुरोध: वेबअनुरोध) → शून्य` requires a live session, one correct Origin and one `X-CSRF-Token` for every method except GET/HEAD/OPTIONS. The token must belong to that session. Duplicate token/Origin headers, incorrect origins, absent tokens and other-session tokens fail. SameSite is not the only CSRF control. Never change data or log out with GET.

**Security middleware** — wrap the entire router with `नया सुरक्षितवेब(सत्रमान: सत्रप्रबंधक, चालक: वेबचालक)`. Its `संभालो(अनुरोध) → वेबउत्तर` checks policy before the inner handler. Responses, including 4xx policy errors, get no-store/nosniff/referrer-policy. Keep login/logout inside this wrapper.

**Authorize request** — `म.अधिकृत(अनुरोध: वेबअनुरोध, भूमिका: पाठ) → सत्र` returns an authenticated session: 401 for absent/anonymous sessions, 403 for a missing role. Empty role permits any authenticated account. It also checks CSRF on state-changing requests.

**Authorized handler** — `नया अधिकृतचालक(सत्रमान: सत्रप्रबंधक, भूमिका: पाठ, चालक: वेबचालक)` protects a route. Its `संभालो(अनुरोध) → वेबउत्तर` calls the inner handler only after authorization. [03-authorization.bhash](examples/03-authorization.bhash) uses both wrappers. Even after a role check, scope SQL by resource owner: login alone never grants access to another account's rows.

**CSRF-protected logout** — `म.समाप्त(अनुरोध: वेबअनुरोध, उत्तर: वेबउत्तर) → शून्य` checks a state-changing method and CSRF, removes the server entry and deletes the cookie. GET/HEAD/OPTIONS return 405. Send the new post-login CSRF token for logout; the pre-login token is invalid.

<a id="प्रवेश-प्रयास-की-सीमा-login-attempt-limiting"></a>

## Login attempt limiting

**Login rate limiter** — `नया प्रवेशरक्षक()` allows five attempts/five minutes and at most १,०२४ active account keys. The other constructor, `नया प्रवेशरक्षक(सीमा: पूर्णांक, अवधि: पूर्णांक, क्षमता: पूर्णांक, घड़ी: सत्रघड़ी)`, supports tests/custom policy: limit १–१००, interval १–३,६००,००० milliseconds, capacity १–१०,०००. Use a monotonic clock like `सत्रघड़ी`.

**Consume login attempt** — call `रक्षक.प्रयासकरो(कुंजी: पाठ) → शून्य` before database lookup and expensive hashing. Use a consistent canonical account key. Full window limit/capacity returns 429; active counters are not evicted to give attackers another attempt. Success also consumes an attempt.

**Dispose limiter** — `रक्षक.बंदकरो() → शून्य` releases memory, is idempotent and can be called automatically by `संसाधन`. Account limits alone are insufficient: add per-client/global limits at the proxy, since attackers can fill someone else's attempt window. Verify a valid dummy hash for nonexistent accounts and return the same status/body as an incorrect password. The demo does both.

<a id="पूर्ण-अनुप्रयोग-में-क्रम-application-walkthrough"></a>

## Application walkthrough

1. Create accounts using [provisioning instructions](../../examples/auth-sessions/README.en.md). Never put plaintext in command arguments; use a one-time environment secret and remove it afterward. Parameterized SQL and a transaction store the salted hash in SQLite.
2. The browser calls `GET /session`, receiving an anonymous cookie and JSON CSRF token. The token stays in memory; the cookie is HttpOnly, requiring no localStorage.
3. The login form sends JSON POST. The browser supplies same-origin Origin; JavaScript adds the CSRF header. Failed middleware prevents the credential handler from running.
4. The handler limits attempts, reads stored hash/role through parameterized SELECT and calls `बदलो` after correct verification. It returns a new cookie and CSRF token.
5. The notes route binds the session user as SQL owner. The client's `owner` field is ignored. The `admin` route has a separate role wrapper. User text is displayed with `textContent`; CSP prevents inline scripts and framing.
6. POST logout removes both server entry and browser cookie. Restart discards memory sessions; SQLite accounts/notes persist.

Production needs an HTTPS reverse proxy, restricted backend access, safe database file permissions/backups and per-client/global limits. This store is for **one process**; shared durable sessions across multiple workers are unavailable. Password reset/MFA/external identity providers are outside this example.

Native tests collect at every allocation to check live session IDs, role lists, CSRF secrets, exception unwinding and disposal. JVM/CLR run the same fixtures. See the [detailed contract and test list](../../docs/authentication.md).
