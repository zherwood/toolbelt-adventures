# Changelog

## 0.8.1
- Fix crash on world load: the gear loader was created before its JSON reader was set up

## 0.8.0
- Guide book: chapters plus a page for every piece of gear, given on first join, or with `/toolbelt guide`
- Guide menu at the tent: chapter quick reference, all gear with numbers, and a button for the book
- Config: `guide.giveBookOnFirstJoin`
- Players who joined before this update receive the book on their next login

## 0.7.0
- Atlas: sea wash and inked coastlines for the explored overworld, like an unfilled treasure map
- Land and sea are remembered per player on a 4-block grid, from loaded chunks only, and sent to the client as the map window moves
- 0.6.0 atlas saves still load

## 0.6.0
- Atlas and Compass: a parchment minimap HUD showing the structures you have found
- Structures are recorded while the atlas is equipped, kept across death, and sent to the client when they change
- Eight symbols for the kinds of place; a structure tag lists the ones not recorded

## 0.5.0
- Ability key (default R, rebindable) and the packet that carries it to the server
- Ability tools: bandages, throwing knives, grappling hook
- Gear descriptions for those three now say what they do

## 0.4.0
- Loadout menu in the tent: equip, unequip and unlock gear, paged, camp-checked on every click
- Unlocking with currency and materials from the inventory, with a price-discount hook
- Starter gear is equipped on first login if there is room
- Passives: seed pouch, lantern hitch, quiver, coin purse, waterskin, weather cloak, muffled boots
- The menu marks gear that has no effect yet
- Config: `quiverRefundChance`, `coinPurseBonus`, `waterskinSaving`
- Gear descriptions rewritten to say what each piece really does

## 0.3.0
- Safe zone: hostile mobs are nudged out of camps, lose interest in protected players, and can't damage them
- Protection covers the owner and party; attacking a mob from inside drops it for 10 seconds
- Exempt mobs: bosses and the `camp_exempt` entity tag
- Stakes block: hurts and slows hostile mobs, wears through four stages, crafted from sticks and flint
- Config: `protectionDropSeconds`, `stakeDamage`, `stakeDurability`, `stakesHurtPlayers`

## 0.2.0
- Tent block in 16 dye colours (stepped A-frame model from vanilla wool and stick textures), with recipe and loot table
- Camps: size from a flood fill of the campfire's light, camp pieces by block tag, making camp by standing still at the fire
- Camp edge particles, camp saved data per dimension, parties by scoreboard team
- Tent menu: rest (refills charges), camp info, show the edge
- Respawn prompt "Return to camp?", with a 60 second lock-out and countdown
- `/toolbelt camp` debug commands
- Config for all of the above

## 0.1.0
- Gear definitions loaded from data packs, 19 pieces
- Player loadout (owned and equipped gear, charges, cooldowns), kept across death
- Starter gear on login
- `/ability` and `/toolbelt` debug commands
