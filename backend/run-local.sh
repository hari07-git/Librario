#!/bin/zsh

set -a

if /usr/libexec/java_home -v 21 >/dev/null 2>&1; then
  export JAVA_HOME=$(/usr/libexec/java_home -v 21)
  export PATH="$JAVA_HOME/bin:$PATH"
fi

if [ -f .env ]; then
  source .env
fi

set +a

mvn -Dmaven.repo.local=.m2 spring-boot:run
