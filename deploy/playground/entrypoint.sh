#!/bin/sh
# SPDX-License-Identifier: Apache-2.0
set -eu
umask 077
# Production identity always refers to the compiler, frontend and host in this image.
export BHASH_COMPILER_JAR=/opt/bhash/compiler.jar BHASH_WEB=/opt/bhash/web BHASH_BROWSER_HOST=/opt/bhash/browser-host
expected=$(sed -n 's/.*"compilerSha256": "\([0-9a-f]*\)".*/\1/p' /opt/bhash/web/version.json)
actual=$(sha256sum /opt/bhash/compiler.jar | cut -d ' ' -f 1)
if [ "$expected" != "$actual" ]; then
    echo 'Playground compiler does not match its public version metadata' >&2
    exit 1
fi
mkdir -p /data/nuget /data/service /data/user-data /tmp/dotnet-home /tmp/bhash-runtime
chmod 700 /tmp/bhash-runtime
if ! cmp -s /opt/bhash/warm-version /data/nuget/.bhash-warmed; then
    cp -R /opt/nuget/. /data/nuget/
    cp /opt/bhash/warm-version /data/nuget/.bhash-warmed
fi
exec java -Xmx256m -cp /opt/bhash/compiler.jar dev.bhash.playground.PlaygroundServer
