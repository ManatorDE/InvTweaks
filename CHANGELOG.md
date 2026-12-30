# Changelog

The section of a version is published as its changelog, also for its alpha and beta versions.

## 1.0.0

**Before you update**

- Needs Minecraft 1.21.11 and Java 21 or newer.
- `config.yml` has a new format. Your settings are taken over on the first start.
- Virtual chests of other plugins, such as backpacks, are no longer sorted, because they cannot be told apart from menus.

**New**

- Shift and right click on an empty slot sorts the open container or your inventory
- `/stash` moves items into containers nearby that already hold the same items
- `/sort lock` locks slots of your inventory, so that sorting and `/stash` leave them out
- `/sort auto`, `/sort refill` and `/sort click` turn features on or off for yourself
- Sorting by category, name or amount
- Your hand is also refilled with food, and broken tools are replaced by the spare with the most similar enchantments
- `/invtweaks reload` reloads the config
- Support for Folia
- Messages in English and German
- Sends anonymous statistics to bStats. Server owners can turn this off in `plugins/bStats/config.yml`.

**Fixed**

- Breaking armor or a cancelled block placement no longer deletes items
- Broken shields and tools in the off hand are replaced in the off hand
- Redstone, seeds, torches and similar items are refilled
- Menus of other plugins are no longer sorted
- `/sort` works for every player by default
- A missing `config.yml` is created even if its folder exists
