# SimpleEconomy

Lightweight economy mod with coins, `/eco` commands, and data-driven quests.

Current version: 0.9.2

Release checklist
================
1) Build the jar:

```powershell
./gradlew.bat clean build
```

2) The release jar will be in:

- `build/libs/simpleeconomy-<version>.jar`

For example:

- `build/libs/simpleeconomy-0.9.2.jar`

3) Put the jar into your instance/server `mods/` folder.

Features
========
- Currency stored per-player (server-side)
- Coin item (`simpleeconomy:coin`) that can be deposited into your balance
- `/eco withdraw <amount>` to convert balance → coin items
- Market block (player shop + server shop)
- Payment Button block (pay a player or burn money to the server)
- Sell Chest (quick selling with configurable prices)
- Quest system that awards money for completing randomized per-category quests

Sell Chest prices
=================
Sell prices are loaded from:

- `config/simpleeconomy/sell_prices.json`

You can use simple unit prices:

```json
{
	"minecraft:cobblestone": 1,
	"minecraft:diamond": 250
}
```

Or bundle (stack) pricing, e.g. sell 64 potatoes for $10:

```json
{
	"minecraft:potato": {
		"unit": 0,
		"bundles": [
			{ "count": 64, "price": 10 }
		]
	}
}
```

Commands
========
- `/eco balance [player]`
- `/eco pay <player> <amount>`
- `/eco give <player> <amount>` (permission level 2)
- `/eco set <player> <amount>` (permission level 2)
- `/eco withdraw <amount>` (cap 500)
- `/eco quests` (shows active quests)
- `/eco quests reload` (permission level 2, only used when `questsLoadFromConfigFolder=true`)

Quests GUI
==========
- Press `B` (configurable) to open the Quests screen (with progress bars).
- You can reroll (redraw) non-completed category quests a limited number of times per reset window.

Coins
=====
- Right-click with coins in hand deposits the entire stack into your balance.

Quests
======
Quests are data-driven and can be edited/extended without recompiling.

Custom Quests (JSON)
====================

You can add or edit quests in two ways:

1) **Datapack (recommended for modpacks):** put JSON under your datapack:

   - `data/simpleeconomy/quests/*.json`
   - `data/simpleeconomy/quest_categories/*.json`

   Apply changes with `/reload`.

2) **Server config folder (recommended for servers):** set `questsLoadFromConfigFolder=true` in the server config.

   Then the mod loads JSON from:

   - `config/simpleeconomy/quests/*.json`
   - `config/simpleeconomy/quest_categories/*.json`

   Apply changes with `/eco quests reload` (permission level 2).

Notes
-----
- The `time` category is special: the quest id `play_time` is always included (if it exists) and cannot be rerolled.
- `mine_block`, `place_block`, and `craft_item` progress does not count in creative/spectator.
- Quest names are translated via `quest.simpleeconomy.<id>`. If no translation exists on the client, the key itself will be shown.
- If `id` is omitted, the filename (without `.json`) is used as the id (works both in datapacks and config-folder loading).

Quest definition schema
----------------------
Each file in `.../quests/*.json` is a single quest.

Required fields:
- `category`: `combat` | `crafting_building` | `mining` | `time`
- `type`: `play_time` | `kill_entity` | `mine_block` | `place_block` | `craft_item`
- `target`: integer (>= 1)
- `reward`: integer (>= 1)

Optional fields:
- `id`: string (defaults to filename)
- `rarity`: `common` | `rare` | `epic` (defaults to `common`)
- `monster_only`: boolean (only for `kill_entity`)
- `entity`: resource location (only for `kill_entity`, e.g. `minecraft:skeleton`)
- `blocks`: array of resource locations (for `mine_block` / `place_block`)
- `block_tag`: resource location (for `mine_block` / `place_block`, e.g. `c:ores`)
- `item`: resource location (for `craft_item`, e.g. `minecraft:stick`)
- `item_tag`: resource location (for `craft_item`)

Matching rules (important)
-------------------------
- `kill_entity`: if `entity` is set, only that mob counts; if `monster_only=true`, only hostile mobs count.
- `mine_block` / `place_block`: if `block_tag` is set, blocks in that tag count; if `blocks` is set, those exact blocks count.

  If **both are omitted**, then *any* block counts.

	(Make sure the tag you reference actually exists, e.g. `minecraft:logs` or a mod-provided tag.)
- `craft_item`: if `item` is set, only that item counts; if `item_tag` is set, items in that tag count.

  If **both are omitted**, then *any* crafted item counts.

Quest pool (category list) schema
--------------------------------
Each file in `.../quest_categories/*.json` maps one category to a list of quest ids.

Fields:
- `category`: `combat` | `crafting_building` | `mining`
- `quests`: array of quest ids (strings)

Rarities & chances
------------------
When selecting a quest from a pool, the mod first chooses a rarity using server config weights:

- `questsWeightCommon`
- `questsWeightRare`
- `questsWeightEpic`

Then it randomly picks a quest of that rarity from the pool.

Examples
--------

**Example 1: kill a specific mob** (`kill_entity`)

```json
{
	"id": "kill_skeletons",
	"category": "combat",
	"type": "kill_entity",
	"rarity": "common",
	"target": 25,
	"reward": 250,
	"entity": "minecraft:skeleton"
}
```

**Example 2: mine a block tag** (`mine_block`)

```json
{
	"id": "mine_ores",
	"category": "mining",
	"type": "mine_block",
	"rarity": "rare",
	"target": 64,
	"reward": 900,
	"block_tag": "c:ores"
}
```

**Example 3: place exact blocks** (`place_block`)

```json
{
	"id": "place_obsidian",
	"category": "crafting_building",
	"type": "place_block",
	"rarity": "epic",
	"target": 16,
	"reward": 2000,
	"blocks": ["minecraft:obsidian"]
}
```

**Example 4: craft an item** (`craft_item`)

```json
{
	"id": "craft_bread",
	"category": "crafting_building",
	"type": "craft_item",
	"rarity": "common",
	"target": 32,
	"reward": 320,
	"item": "minecraft:bread"
}
```

**Example pool file** (`quest_categories/mining.json`)

```json
{
	"category": "mining",
	"quests": [
		"mine_ores",
		"mine_diamond_ore",
		"mine_iron_ore"
	]
}
```

Server Config
============
- `questsEnabled` enables/disables quests
- `questsResetMinutes` controls reset period
- `questsRerollsPerReset` how many quest rerolls each player gets per reset window
- `questsWeightCommon` / `questsWeightRare` / `questsWeightEpic` rarity chances when choosing a quest from a pool
- `questsLoadFromConfigFolder` loads quests/pools from the server config folder instead of datapacks
- `questsConfigFolderAutoCopyDefaults` auto-copies the built-in quest JSON into the config folder when enabled and the folders are empty

Reloading
=========
Use `/reload` to reload quest definitions + category pools after changing datapacks.

Dev Notes
=========
If your IDE is missing libraries, run `gradlew --refresh-dependencies`. Use `gradlew clean` to reset build outputs.

Mapping Names
=============
This project uses Mojang official mappings. License info:
https://github.com/NeoForged/NeoForm/blob/main/Mojang.md

Resources
=========
Community Documentation: https://docs.neoforged.net/
NeoForged Discord: https://discord.neoforged.net/
