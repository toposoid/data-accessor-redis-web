#!/bin/bash

_JAVA_OPTIONS=""
if [ -n "${TOPOSOID_JVM_XMS}" ]; then
  _JAVA_OPTIONS="$_JAVA_OPTIONS -Xms$TOPOSOID_JVM_XMS "
else
  _JAVA_OPTIONS="$_JAVA_OPTIONS -Xms512m "
fi
if [ -n "${TOPOSOID_JVM_XMX}" ]; then
  _JAVA_OPTIONS="$_JAVA_OPTIONS -Xmx$TOPOSOID_JVM_XMX "
else
  _JAVA_OPTIONS="$_JAVA_OPTIONS -Xmx1g "
fi
if [ -n "${TOPOSOID_JVM_XSS}" ]; then
  _JAVA_OPTIONS="$_JAVA_OPTIONS -Xss$TOPOSOID_JVM_XSS "
else
  _JAVA_OPTIONS="$_JAVA_OPTIONS -Xss512k "
fi

export _JAVA_OPTIONS=$_JAVA_OPTIONS
mkdir -p /tmp/share
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out /app/data-accessor-redis-web/target/universal/data-accessor-redis-web-0.7-SNAPSHOT/private_key.pem
openssl pkey -in /app/data-accessor-redis-web/target/universal/data-accessor-redis-web-0.7-SNAPSHOT/private_key.pem -pubout -out /tmp/share/public_key.pem
chmod 777 /tmp/share/public_key.pem
cd /app/data-accessor-redis-web/target/universal
data-accessor-redis-web-0.7-SNAPSHOT/bin/data-accessor-redis-web
