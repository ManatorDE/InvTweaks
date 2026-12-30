# InvTweaks
This plugin adds simple inventory sorting and more to your Spigot, Paper or Folia server!

It needs Minecraft 1.21.11 or newer and Java 21 or newer.

# Features:
- Sorts chests, barrels, shulker boxes and ender chests when you close them
- Sorts your own inventory with a command
- Sorts the open container or your inventory when you right click an empty slot with shift
- Moves items into containers nearby that already hold the same items
- Keeps the slots that you locked out of sorting and moving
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
| /sort click | Turns sorting by click on or off for you | invtweaks.sort (everyone) |
| /sort lock | Opens a menu in which you lock slots of your inventory | invtweaks.sort (everyone) |
| /stash | Moves items from your inventory, without the hotbar, into containers nearby | invtweaks.stash (everyone) |
| /invtweaks togglechestsorting | Turns chest sorting on or off for the server. The same works with `togglebarrelsorting`, `toggleshulkersorting` and `toggleendersorting` | invtweaks.base (operators) |
| /invtweaks reload | Reloads `config.yml` | invtweaks.base (operators) |

# Config:
`config.yml` sets which containers are sorted, whether items are sorted by category, name or amount, the order of the categories, whether players can sort by click, and how far `/stash` reaches. Settings from older versions are taken over automatically.

# Statistics:
The plugin sends anonymous statistics, such as the number of servers and players, to [bStats](https://bstats.org/plugin/bukkit/InvTweaks/36374). To turn this off for all plugins on your server, set `enabled: false` in `plugins/bStats/config.yml`.
