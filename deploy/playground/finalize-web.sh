#!/bin/sh
# SPDX-License-Identifier: Apache-2.0
set -eu
compiler=$1
web=$2
revision=$3
printf '%s\n' "$revision" | grep -Eq '^([0-9a-f]{40}|development)$'
digest=$(sha256sum "$compiler" | cut -d ' ' -f 1)
sed -i "s/__BHASH_COMPILER_SHA256__/$digest/g; s/__BHASH_PLAYGROUND_REVISION__/$revision/g" "$web/version.json"
grep -F "\"compilerSha256\": \"$digest\"" "$web/version.json" >/dev/null
