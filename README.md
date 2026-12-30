# InvTweaks
This plugin adds simple inventory sorting and more to your Spigot, Paper or Folia server!

It needs Minecraft 1.21.11 or newer and Java 21 or newer. For older servers, use version 0.0.4.

# Features:
- Sorts chests, barrels, shulker boxes and ender chests when you close them
- Sorts your own inventory with a command
- Replaces broken tools in your hand, preferably with one that has the same enchantments
- Refills your hand when you placed your last block or ate your last food
- Every player can turn these off for themselves
- Messages in English and German, depending on the language of the client

# Commands:
| Command | Description | Permission |
|---|---|---|
| /sort | Sorts your own inventory, without the hotbar | invtweaks.sort (everyone) |
| /sort auto | Turns automatic container sorting on or off for you | invtweaks.sort (everyone) |
| /sort refill | Turns refilling your hand on or off for you | invtweaks.sort (everyone) |
| /invtweaks togglechestsorting | Turns chest sorting on or off for the server. The same works with `togglebarrelsorting`, `toggleshulkersorting` and `toggleendersorting` | invtweaks.base (operators) |
| /invtweaks reload | Reloads `config.yml` | invtweaks.base (operators) |

# Config:
`config.yml` sets which containers are sorted, whether items are sorted by category, name or amount, and the order of the categories. Settings from older versions are taken over automatically.
