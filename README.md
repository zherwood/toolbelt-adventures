# Xenos Toolbelt

A NeoForge 1.21.1 mod. Players carry a loadout of field gear: one ability tool and three passives. The loadout can only be changed at a camp (campfire + tent + a few comforts). The full design is in the design notes doc.

## Status

All 6 build steps are done:

- **Step 1:** gear definitions as data (19 pieces), the player's loadout (kept across death), starter gear on login, `/ability` and the `/toolbelt` debug commands.
- **Step 2:** camps. A tent block in 16 colours, the campfire-light flood fill that sizes a camp, making camp, the glowing camp edge, parties by scoreboard team, and the respawn prompt with its lock-out.

- **Step 3:** the camp's safe zone and the stakes (see below).

- **Step 4:** the loadout menu in the tent, gear unlocks, and the passives that need no client code (below).

- **Step 5:** the ability key (default **R**, rebindable under Controls > Xenos Toolbelt) and the first three tools.

- **Step 6:** the atlas, a parchment minimap at the top of the screen.

Not yet: the other six ability tools, and Pack Frame and Scales and Ledger have no effect. Sleeping in the tent is not done yet either.

## How a camp works

1. Light a campfire, place a tent (3 wool of one colour, 2 sticks, 1 string) and at least one more camp piece inside its light: a barrel, chest, crafting or cooking station, lantern, banner or bed. The list is the block tag `xenostoolbelt:camp_pieces`.
2. Sneak with an empty hand and use the campfire, then stand still for 10 seconds. The bar on the action bar fills, and the camp is made.
3. The camp is every block the fire's light reaches at level 8 or more (about a 7-block diamond in the open). A soul campfire gives a much smaller camp. Torches and lanterns don't enlarge it.
4. The camp ends if the fire goes out or breaks, or the tent or pieces are removed.
5. Party members (same scoreboard team: `/team add`, `/team join`) can add their own tents, up to 8 per camp. Each tent is its owner's respawn point.
6. After dying you respawn at your bed as usual, then a menu offers to return to camp. After returning, dying again within 60 seconds skips the offer.
7. Camps must be 32 blocks apart. One camp per player. Overworld only, unless `otherDimensions` is on (then a camp also needs a lodestone).

## Loadout and gear

Use a tent in your camp and pick **Loadout**. Click gear you own to equip or unequip it, or gear you don't own to unlock it (a confirm screen shows the price: some currency, some materials, or both, taken from your inventory). With one ability slot, picking another ability swaps it in. The screen only works while you are in your camp, and checks that on every click. New players are given the starter gear and have it equipped if there is room; changing it later happens at a camp.

Passives that work now (only while equipped):

| Gear | Effect |
| --- | --- |
| Seed Pouch | Fully grown wheat, carrots, potatoes, beetroot and nether wart you break are replanted, using one seed from your pack (about half a second later, so seeds dropped by the crop can be used). The crops are the block tag `xenostoolbelt:replantable_crops`. |
| Lantern Hitch | Hostile mobs can't spawn naturally within 8 blocks of you. (This is the effect of lighting the ground; it does not light anything up.) |
| Quiver | 35% of the arrows you shoot come straight back to your pack. |
| Coin Purse | Trades that pay you in the currency item pay 10% extra (a chance of a whole extra item for small amounts). |
| Waterskin | A quarter of your hunger drain is saved. |
| Weather Cloak | You don't freeze in powder snow or the cold. |
| Atlas and Compass | A parchment map at the top of the screen (see below). |
| Muffled Boots | Your steps make no vibrations (sculk sensors and wardens don't hear them), and mobs see you at 80% range. |

Pack Frame and Scales and Ledger do nothing yet, and only three ability tools work so far (below). The loadout screen says so for each piece. A pack can add a price discount (for a profession, say) with `Unlocks.addDiscount`.

## The atlas

With Atlas and Compass equipped, a small parchment map shows at the top of the screen. It is deliberately abstract: no mobs, and only the barest terrain. Like a treasure map before it is filled in, it shows the sea as a pale blue wash and inks the coastlines of the land you have explored, and leaves everywhere else blank. It also shows the places you have found as little symbols (village, outpost, mansion, sea ruin, temple, fortress, deep ruin, other), north at the top, an arrow for the way you are facing, and the nearest place with its distance underneath. The edge of the map is 256 blocks away.

Land and sea are noted for the loaded chunks within 8 chunks of you (never forcing the world to generate anything), as a 4-block grid, so the map fills in as you travel and is kept across death. This is the overworld only. Places are recorded once a second while the atlas is equipped, when you are standing in or within about 16 blocks of a structure, and the list is kept across death. Only the dimension you are in is shown. Common or tiny structures (mineshafts, ruined portals, buried treasure, nether fossils) are skipped: that list is the structure tag `xenostoolbelt:atlas_ignore`, which a pack can edit. The map is drawn from plain rectangles, so there are no texture files; it is hidden while the F3 screen is up. Atlas data saved by 0.6.0 still loads.

## Ability tools

Press **R** (or use `/ability`) to use the equipped ability tool. It needs a charge and no cooldown; a tool that can't be used right now (nothing in reach, not hurt) spends nothing. Charges come back when you rest at a camp (tent menu > Rest); cooldowns count down on their own.

| Tool | Charges / cooldown | Effect |
| --- | --- | --- |
| Bandages | 3 / 60 s | Heals three hearts. Not usable at full health. |
| Throwing Knives | 5 / 20 s | Hits the first creature in your line of sight, up to 20 blocks, for three hearts. The knife is instant (no flying entity), with a spark trail. Walls block it. |
| Grappling Hook | 3 / 45 s | Pulls you toward the block you are looking at, up to 32 blocks, then you float down for 3 seconds. The launch is tuned by feel, not tested. |

Rappelling Kit, Bola, Smoke Bomb, Blasting Charge, Ore Survey and Glider do nothing yet.

## Safe zone and stakes

- **Safe zone.** Inside a camp, hostile mobs (anything that counts as an enemy) are pushed out of the firelight, forget the people inside, and can't damage them, including with arrows and explosions. It is not invincibility: falls, lava, drowning, hunger and other players still hurt. It covers the camp's owner and party (same scoreboard team); strangers get no protection. Bosses and the entity tag `xenostoolbelt:camp_exempt` (dragon, wither, warden, elder guardian) are left alone.
- **Attacking from inside.** Hitting a hostile mob from inside a camp drops your protection for 10 seconds. A message on the action bar says when it is back.
- **Stakes.** Craft 4 from 4 sticks and a flint. Place them on the ground just outside the light's edge. Hostile mobs that walk into them take 4 damage (2 hearts) and are slowed. They have no collision, so mobs walk straight in, and they wear through four visible stages, lasting about 20 hits in all. They never hurt players unless `stakesHurtPlayers` is on, and then not the placer's party.

## Commands

| Command | Who | What it does |
| --- | --- | --- |
| `/ability` | anyone | Uses the equipped ability tool (checks charges and cooldown) |
| `/toolbelt list` | anyone | Lists the catalog: `[x]` equipped, `[o]` owned |
| `/toolbelt info` | anyone | Shows slots, charges and cooldowns |
| `/toolbelt camp info` | anyone | Describes the camp you are standing in |
| `/toolbelt camp show` | anyone | Makes the camp edge glow |
| `/toolbelt camp force` | op | Makes a camp at the nearest lit campfire without the wait (it must still be valid) |
| `/toolbelt camp end` | op | Ends your camp |
| `/toolbelt camp unlock` | op | Clears your respawn lock-out |
| `/toolbelt give <gear\|all>` | op | Grants gear |
| `/toolbelt take <gear\|all>` | op | Removes gear |
| `/toolbelt equip <gear>` | op | Equips owned gear, ignoring the camp rule |
| `/toolbelt unequip <gear>` | op | Unequips gear |
| `/toolbelt refill` | op | Refills all charges |
| `/toolbelt resetcooldowns` | op | Clears all cooldowns |

## Gear files

`tools/generate.py` writes the gear JSON, the tent models, recipes and loot tables, and the English names. Edit the table in it and re-run, or edit the JSON directly. A data pack can add or replace gear with the same layout. An `effect` field can point several pieces at one piece of code; it defaults to the file name.

## Config

`config/xenostoolbelt-common.toml`:

| Option | Default |
| --- | --- |
| `passiveSlots` | 3 |
| `abilitySlots` | 1 |
| `currencyItem` | `minecraft:emerald` |
| `lightThreshold` (camp size) | 8 |
| `extraPieces` | 1 |
| `makeCampSeconds` | 10 |
| `respawnLockoutSeconds` | 60 |
| `campSpacing` | 32 |
| `tentsPerCamp` | 8 |
| `otherDimensions` | false |
| `protectionDropSeconds` | 10 |
| `stakeDamage` | 4 |
| `stakeDurability` | 20 |
| `stakesHurtPlayers` | false |
| `quiverRefundChance` | 0.35 |
| `coinPurseBonus` | 0.1 |
| `waterskinSaving` | 0.25 |

## Building

`./gradlew build` (Java 21). The jar is `build/libs/xenostoolbelt-<version>.jar`. On GitHub, each push builds it and attaches it to the run as the `xenostoolbelt-jar` artifact.

The license in `mods.toml` is "All Rights Reserved" as a placeholder. Change it to whatever you intend.

## In-game guide

There are two ways to read about the mod without leaving the game.

- **The guide book.** A written book with chapters on making a camp, tents, loadouts, ability tools, the safe zone and returning to camp, followed by one page for every piece of gear. Each player gets one the first time they join (turn that off with `guide.giveBookOnFirstJoin`), and anyone can get another with `/toolbelt guide` or from the Guide button in the tent menu. The book is a snapshot taken when it is given, so ask for a new one after you change the config or the gear files.
- **The Guide menu.** The Guide button in the tent menu shows each chapter with its key points on hover, a list of all gear with its charges, cooldown, range and cost, and a button that hands out the book. This menu is always current.

The words are in the language file under `guide.xenostoolbelt.*`. The numbers (seconds, distances, slots, prices, charges) are filled in from the config and the gear files, so they match the server. The gear descriptions themselves are fixed text, so if you change what a piece of gear does, update its `gear.xenostoolbelt.<name>.desc` line too.
