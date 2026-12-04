<a id="linux-पर-भाष-वेब-अनुप्रयोग-का-परिनियोजन"></a>

# Deploying a Bhash web application on Linux

[हिन्दी संस्करण](deployment-hi.md)

The board is one Linux process. Caddy, Nginx or Apache accepts public HTTPS and forwards requests to `127.0.0.1:8080` on the same machine. Bhash routes and executable are identical for all three proxies. For WebSocket, the proxy sends HTTP/1.1 Upgrade on the backend connection.

<a id="१-एक-बार-संकलित-करें"></a>

## 1. Compile once

Prepare the Linux [native toolchain](../../docs/managed-native-toolchain.en.md). Run from the repository root:

```sh
mvn -DskipTests package
java -jar target/bhash-compiler-0.1.0-SNAPSHOT.jar compile \
  examples/live-task-board/bhash.project --target native -o target/live-task-board
```

Place the executable and `index.html`, `app.js`, `style.css` in `/opt/bhash-board`. Use a separate writable SQLite directory. Replace `board.example.org` below with your DNS name. Run the board as a service account. Supply three distinct passwords of at least १२ characters to that account in `BHASH_BOARD_ALICE_PASSWORD`, `BHASH_BOARD_BOB_PASSWORD` and `BHASH_BOARD_CHARLIE_PASSWORD`.

```sh
/opt/bhash-board/live-task-board --port=8080 \
  --origin=https://board.example.org --assets=/opt/bhash-board \
  --db=/var/lib/bhash-board/board.db
```

Omit `--local=true` for public service. `--origin` sets the application's HTTPS origin. The proxy must forward the original `Host` and browser `Origin`. The application does not rely on `X-Forwarded-Proto` or `X-Forwarded-For` for origin or identity. If your own application uses these headers, accept values only from your trusted proxy. Login cookies have `Secure`, `HttpOnly` and `SameSite=Lax`.

<a id="२-सार्वजनिक-https-के-लिए-एक-प्रॉक्सी-चुनें"></a>

## 2. Choose one public HTTPS proxy

### Caddy

```caddy
board.example.org {
    reverse_proxy 127.0.0.1:8080
}
```

Caddy obtains and renews public certificates according to its HTTPS configuration. [Caddy reverse proxy](https://caddyserver.com/docs/caddyfile/directives/reverse_proxy)

### Nginx

Put `map` in the `http` block. Supply certificate/key paths from your TLS configuration.

```nginx
map $http_upgrade $connection_upgrade {
    default upgrade;
    '' close;
}
server {
    listen 443 ssl;
    server_name board.example.org;
    ssl_certificate /etc/tls/board/fullchain.pem;
    ssl_certificate_key /etc/tls/board/privkey.pem;

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_http_version 1.1;
        proxy_set_header Host $http_host;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection $connection_upgrade;
        proxy_read_timeout 300s;
    }
}
```

[Nginx WebSocket proxying](https://nginx.org/en/docs/http/websocket.html)

### Apache HTTP Server

Use Apache 2.4.47 or later with modules `ssl`, `proxy` and `proxy_http`.

```apache
<VirtualHost *:443>
    ServerName board.example.org
    SSLEngine on
    SSLCertificateFile /etc/tls/board/fullchain.pem
    SSLCertificateKeyFile /etc/tls/board/privkey.pem
    ProxyRequests Off
    ProxyPreserveHost On
    ProxyPass / http://127.0.0.1:8080/ upgrade=websocket retry=0
    ProxyPassReverse / http://127.0.0.1:8080/
</VirtualHost>
```

[Apache mod_proxy and WebSocket Upgrade](https://httpd.apache.org/docs/2.4/mod/mod_proxy.html#protoupgrade)

<a id="३-स्वास्थ्य-जाँचें-और-सेवा-फिर-चलाएँ"></a>

## 3. Check health and restart the service

```sh
curl --fail https://board.example.org/healthz
```

`200` and `ok` show that both proxy and application respond. Log in as Alice and Bob in two independent browser sessions. Add a task in one and observe the change in the other.

For persistent operation, adapt the service account, paths and arguments in the [systemd example](../web-tasks/deploy/bhash-tasks.service) to your board. Store passwords in a protected environment file readable by the service account. To stop, use systemd's ordinary `SIGTERM` and allow at least १५ seconds. On restart, browsers log in again, establish new WebSockets and see tasks persisted in SQLite. This example uses one application process. Sessions and live notifications remain in that process's memory.

<a id="४-तीनों-प्रॉक्सी-की-जाँच-दोहराएँ"></a>

## 4. Repeat validation for all three proxies

Install Caddy, Nginx, Apache, OpenSSL and `libnss3-tools` on Ubuntu. Run as an ordinary Linux user:

```sh
python -m pip install playwright==1.58.0
python -m playwright install --with-deps chromium
python examples/live-task-board/verify_deployment.py target/live-task-board
```

The test creates separate temporary SQLite files and certificates for all three proxies. A temporary Chromium profile trusts the test CA. For each proxy it checks HTTPS, secure cookies, WSS updates between two clients and `SIGTERM` with open sockets. The application then returns on the same port and old tasks reappear after a new login. [GitHub Actions validation](../../.github/workflows/deployment-portability.yml)
