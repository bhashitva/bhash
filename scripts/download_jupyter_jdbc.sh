#!/usr/bin/env bash
set -euo pipefail

case "$1" in
  mysql)
    artifact=com/mysql/mysql-connector-j/9.3.0/mysql-connector-j-9.3.0.jar
    checksum=6c8e6692b521376d89bc5618c16cdeaf8c61854329f4fa25677ed08776c5bb76
    ;;
  sqlserver)
    artifact=com/microsoft/sqlserver/mssql-jdbc/12.10.2.jre11/mssql-jdbc-12.10.2.jre11.jar
    checksum=dbf27d0d7ff85f133bbc80b0282ec2cd4d1fa1f0954033dd6bbd68612a1c0a6e
    ;;
  *)
    printf 'Unknown JDBC driver: %s\n' "$1" >&2
    exit 2
    ;;
esac

mkdir -p -- "$2"
destination="$2/${artifact##*/}"
temporary=$(mktemp -- "$destination.XXXXXX")
trap 'rm -f -- "$temporary"' EXIT

# The Central mirror lets CI proceed when the primary endpoint is rate-limited.
if ! curl --fail --silent --show-error --location --connect-timeout 10 --max-time 45 \
    "https://repo.maven.apache.org/maven2/$artifact" --output "$temporary"; then
  curl --fail --silent --show-error --location --retry 2 --connect-timeout 10 --max-time 45 \
    "https://maven-central.storage-download.googleapis.com/maven2/$artifact" --output "$temporary"
fi
printf '%s  %s\n' "$checksum" "$temporary" | sha256sum --check
mv -- "$temporary" "$destination"
