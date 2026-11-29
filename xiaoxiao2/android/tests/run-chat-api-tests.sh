#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${JSON_JAR:?Set JSON_JAR to the absolute path of an org.json JAR (e.g. 20240303)}"
jdk="${JAVA_HOME:+$JAVA_HOME/bin/}"
temp="$(mktemp -d)"
trap 'rm -rf "$temp"' EXIT
password=local-test-only
"${jdk}keytool" -genkeypair -alias mock -keyalg RSA -keysize 2048 -validity 2 -dname CN=localhost -ext SAN=dns:localhost -keystore "$temp/tls.p12" -storetype PKCS12 -storepass "$password" -noprompt >/dev/null 2>&1
"${jdk}javac" -encoding UTF-8 -cp "$JSON_JAR" -d "$temp" src/com/xiaoxiao/pet/{ChatEndpoint,ChatApi}.java tests/com/xiaoxiao/pet/ChatApiTest.java
"${jdk}java" -Djavax.net.ssl.trustStore="$temp/tls.p12" -Djavax.net.ssl.trustStorePassword="$password" -cp "$temp:$JSON_JAR" com.xiaoxiao.pet.ChatApiTest "$temp/tls.p12" "$password"
