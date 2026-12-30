#!/usr/bin/env bash
# Uploads the plugin to Modrinth. Does nothing if Modrinth already has the version.
# Usage: publish-modrinth.sh <version> <jar>
# Environment: MODRINTH_TOKEN, MODRINTH_PROJECT, GAME_VERSIONS and LOADERS (separated by spaces)
set -euo pipefail
source "$(dirname "$0")/release.sh"

version=$1
jar=$2
api=${MODRINTH_API:-https://api.modrinth.com/v2}
user_agent="InvTweaks release workflow"

# Until Modrinth has approved the project, it is only visible with the token
auth=()
[ -z "${MODRINTH_TOKEN:-}" ] || auth=(-H "Authorization: $MODRINTH_TOKEN")

get() {
  curl -sS --fail-with-body --retry 3 --max-time 60 -A "$user_agent" "${auth[@]}" "$api/$1"
}

project=$(get "project/$MODRINTH_PROJECT") || fail "Modrinth did not return the project. If it is still a draft, the repository secret MODRINTH_TOKEN is needed: $project"
project_id=$(jq -r '.id' <<< "$project")
echo "project_status=$(jq -r '.status' <<< "$project")" >> "${GITHUB_OUTPUT:-/dev/null}"
versions=$(get "project/$project_id/version?include_changelog=false") || fail "Modrinth did not return the versions: $versions"
if jq -e --arg version "$version" 'any(.[]; .version_number == $version)' <<< "$versions" > /dev/null; then
  echo "::notice::Modrinth already has version $version"
  exit 0
fi

[ -n "${MODRINTH_TOKEN:-}" ] || fail "The repository secret MODRINTH_TOKEN is missing. Add it, then re-run this job."
check_release "$version" "$jar"

data=$(jq -nc --arg project "$project_id" --arg version "$version" --arg type "$(release_type "$version")" \
  --arg changelog "$(changelog "$version")" --arg game_versions "$GAME_VERSIONS" --arg loaders "$LOADERS" '
  def words: [splits("\\s+") | select(. != "")];
  {
    project_id: $project,
    name: "InvTweaks \($version)",
    version_number: $version,
    version_type: $type,
    changelog: $changelog,
    game_versions: ($game_versions | words),
    loaders: ($loaders | words),
    dependencies: [],
    featured: false,
    status: "listed",
    file_parts: ["file"],
    primary_file: "file"
  }')

# No retry: a repeated upload could publish the same version twice.
response=$(curl -sS --fail-with-body --max-time 300 -A "$user_agent" "${auth[@]}" \
  --form-string "data=$data" -F "file=@$jar;type=application/java-archive" "$api/version") \
  || fail "The upload to Modrinth failed: $response"
id=$(jq -r '.id // empty' <<< "$response" 2> /dev/null) || true
[ -n "$id" ] || fail "Modrinth answered without a version ID: $response"

echo "::notice::Published InvTweaks $version on Modrinth: https://modrinth.com/plugin/$MODRINTH_PROJECT/version/$id"
echo "published=true" >> "${GITHUB_OUTPUT:-/dev/null}"
