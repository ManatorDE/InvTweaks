#!/usr/bin/env bash
# Tests choose-tests.sh with a temporary repository and a replacement for gh
set -euo pipefail

script=$(realpath "$(dirname "$0")/choose-tests.sh")
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir "$work/bin"
cat > "$work/bin/gh" <<'GH'
#!/usr/bin/env bash
[ -z "${GH_FAILS:-}" ] || exit 1
case $2 in
  */pulls) echo "$PULL" ;;
  */runs\?*) echo "$RUNS" ;;
  *) exit 1 ;;
esac
GH
chmod +x "$work/bin/gh"
export PATH="$work/bin:$PATH" GITHUB_REPOSITORY=a/b GITHUB_OUTPUT="$work/output" RUNS=1 PULL=

git init --quiet --initial-branch main "$work/repo"
cd "$work/repo"
git config user.name test
git config user.email test@example.org
git config commit.gpgsign false
git remote add origin "$work/repo"

commit() { # <file>
  mkdir -p "$(dirname "$1")"
  echo "$RANDOM$RANDOM" >> "$1"
  git add .
  git commit --quiet --message "$1"
}

check() { # <expected> <event> <description>
  : > "$GITHUB_OUTPUT"
  GITHUB_EVENT_NAME=$2 GITHUB_SHA=$(git rev-parse HEAD) "$script" 1.0.0 > /dev/null 2>&1
  if [ "$(cat "$GITHUB_OUTPUT")" != "full=$1" ]; then
    echo "::error::$3: expected full=$1, got $(cat "$GITHUB_OUTPUT")"
    exit 1
  fi
  echo "ok: $3"
}

commit src/Plugin.java
commit docs/guide.md
check false pull_request "documentation only"
commit website/invtweaks.json
check false pull_request "website entry only"
commit src/Plugin.java
check true pull_request "code"
commit .github/workflows/ci.yml
check true pull_request "workflow"
check true schedule "weekly run"

# A pull request that is squashed into main
git checkout --quiet -b feature
commit src/Plugin.java
git update-ref refs/pull/1/head HEAD
PULL="1 $(git rev-parse HEAD)"
git checkout --quiet main
git merge --quiet --squash feature > /dev/null 2>&1
git commit --quiet --message squashed
check true push "version not published yet"
git tag v1.0.0
check true push "published from this commit"
git tag --force v1.0.0 HEAD^1 > /dev/null
check false push "same files as the pull request"
RUNS=0 check true push "pull request did not pass"
PULL='' check true push "push without a pull request"
GH_FAILS=1 check true push "GitHub does not answer"

# main moved on after the pull request was tested
git checkout --quiet -b outdated
commit src/Other.java
git update-ref refs/pull/2/head HEAD
PULL="2 $(git rev-parse HEAD)"
git checkout --quiet main
commit src/Plugin.java
git merge --quiet --squash outdated > /dev/null 2>&1
git commit --quiet --message squashed
check true push "outdated pull request"
