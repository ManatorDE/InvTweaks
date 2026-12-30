#!/usr/bin/env bash
# Announces a published version on Discord.
# Usage: notify-discord.sh <version>
# Environment: DISCORD_WEBHOOK_URL, MODRINTH_STATUS (the link to Modrinth is left out until it is "approved")
set -euo pipefail
source "$(dirname "$0")/release.sh"

version=$1

if [ -z "${DISCORD_WEBHOOK_URL:-}" ]; then
  echo "::warning::No message sent to Discord, because the repository secret DISCORD_WEBHOOK_URL is missing."
  exit 0
fi

site="https://dev.manator.org/plugins/minecraft-plugins?plugin=invtweaks"
modrinth="https://modrinth.com/plugin/invtweaks-plugin/versions"
curseforge="https://www.curseforge.com/minecraft/bukkit-plugins/invtweaks/files"

# The template for all versions. Discord only pings @everyone from "content", not from an embed,
# and allows 4096 characters in the description.
message=$(jq -nc --arg version "$version" --arg changelog "$(changelog "$version")" \
  --arg site "$site" --arg modrinth "$modrinth" --arg curseforge "$curseforge" \
  --arg modrinth_status "${MODRINTH_STATUS:-}" '
  ($changelog | sub("^\\s+"; "") | if length > 3900 then .[:3900] + " …" else . end) as $changes
  | {
    content: "@everyone **InvTweaks \($version)** has been released!",
    allowed_mentions: { parse: ["everyone"] },
    embeds: [{
      title: "What changes in InvTweaks \($version)",
      url: $site,
      description: $changes,
      color: 5763719,
      fields: [
        (select($modrinth_status == "approved") | { name: "Modrinth", value: "[Download](\($modrinth))", inline: true }),
        { name: "CurseForge", value: "[Download](\($curseforge))", inline: true },
        { name: "Plugin page", value: "[dev.manator.org](\($site))", inline: true }
      ]
    }]
  }')

response=$(curl -sS --fail-with-body --max-time 60 -H "Content-Type: application/json" \
  --data-binary @- "$DISCORD_WEBHOOK_URL?wait=true" <<< "$message") \
  || fail "Discord refused the message: $response"

echo "::notice::Announced InvTweaks $version on Discord"
