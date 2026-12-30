#!/usr/bin/env bash
# Decides whether CodeQL, the tests on Java 25 and the end-to-end tests have to run. The other checks always run.
# Usage: choose-tests.sh <version>
# Environment: GITHUB_EVENT_NAME, GITHUB_REPOSITORY, GITHUB_SHA, GH_TOKEN
#
# The output "full" is false in two cases:
# - A pull request only changes documentation or the website entry.
# - A push publishes nothing new, and its pull request already passed with exactly the same files.
# In case of doubt, everything runs.
set -euo pipefail

version=$1

finish() {
  echo "::notice::$2"
  echo "full=$1" >> "${GITHUB_OUTPUT:-/dev/null}"
  exit 0
}

# Whether the pull request of this commit was up to date with its branch and passed
tested_before() {
  local pull number head runs
  pull=$(gh api "repos/$GITHUB_REPOSITORY/commits/$GITHUB_SHA/pulls" \
    --jq "[.[] | select(.merge_commit_sha == \"$GITHUB_SHA\")][0] | select(. != null) | \"\(.number) \(.head.sha)\"") || return 1
  [ -n "$pull" ] || return 1
  read -r number head <<< "$pull"
  git fetch --quiet origin "refs/pull/$number/head" || return 1
  git merge-base --is-ancestor HEAD^1 "$head" || return 1
  git diff --quiet "$head" HEAD || return 1
  runs=$(gh api "repos/$GITHUB_REPOSITORY/actions/workflows/ci.yml/runs?event=pull_request&status=success&head_sha=$head" \
    --jq .total_count) || return 1
  [ "$runs" -gt 0 ]
}

case $GITHUB_EVENT_NAME in
  pull_request)
    # HEAD is the merge of the pull request into its target, so the first parent is the target
    if git diff --quiet HEAD^1 HEAD -- . ':(exclude)website' ':(exclude,glob)**/*.md'; then
      finish false "Only documentation changed, so CodeQL, Java 25 and the end-to-end tests are skipped."
    fi
    ;;
  push)
    # A version without a tag is about to be published. If the tag is on this commit, a repeated run may have to publish
    # what is still missing. Both always get all tests.
    tag=$(git rev-parse --quiet --verify "refs/tags/v$version^{commit}") || tag=
    if [ -n "$tag" ] && [ "$tag" != "$(git rev-parse HEAD)" ] && tested_before; then
      finish false "The pull request already passed with the same files and nothing is published, so CodeQL, Java 25 and the end-to-end tests are skipped."
    fi
    ;;
esac
finish true "All tests run."
