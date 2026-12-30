#!/usr/bin/env bash
# Local checks, required before every push (.githooks/pre-push refuses a
# commit that did not pass here). Enable the hook once per clone:
#   git config core.hooksPath .githooks
# Needs JDK 8 (JAVA8_HOME), JDK 25, Maven and Docker.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

step() { # name command... (output shown only on failure)
    local name=$1 output start=$SECONDS
    shift
    if output=$("$@" 2>&1); then
        printf '%-42s ok (%ss)\n' "$name" $((SECONDS - start))
    else
        printf '%-42s FAILED\n%s\n' "$name" "$(tail -40 <<< "$output")"
        exit 1
    fi
}

step "Build and unit tests, both applications" scripts/build.sh
step "Contract: legacy" contract/run.sh legacy
step "Contract and races: modern" contract/run.sh app
# The legacy application moves dates by a day here.
step "Contract: modern, in Sao Paulo time" contract/run.sh app -Dtarget.timezone=America/Sao_Paulo
if command -v gitleaks > /dev/null; then
    step "Secrets (gitleaks)" gitleaks git --no-banner --log-level warn .
fi

if [ -n "$(git status --porcelain)" ]; then
    echo "Uncommitted changes: commit them, then run scripts/verify.sh again." >&2
    exit 1
fi
git rev-parse HEAD > "$(git rev-parse --git-dir)/verified"
echo "Verified $(git rev-parse --short HEAD): ready to push."
