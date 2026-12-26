#!/usr/bin/env python3
"""Regenerates the gear JSON files, the tent block files and en_us.json from the tables below.
Run from the repo root:  python3 tools/generate.py
Edit the numbers here (or edit the JSON by hand; a data pack can also override any file)."""
import json, os

NS = "xenostoolbelt"
GEAR_DIR = f"src/main/resources/data/{NS}/xenos_gear"
LANG = f"src/main/resources/assets/{NS}/lang/en_us.json"

# id: (kind, icon, charges, cooldown_s, range, starter, currency, [(item, count)], name, description)
P, A = "passive", "ability"
GEAR = {
    # ---- passives ----
    "seed_pouch": (P, "minecraft:wheat_seeds", 0, 0, 0, True, 0, [], "Seed Pouch", "Mature crops you break are replanted for you, using a seed from your pack."),
    "lantern_hitch": (P, "minecraft:lantern", 0, 0, 8, True, 0, [], "Lantern Hitch", "Hostile mobs can't spawn within 8 blocks of you."),
    "quiver": (P, "minecraft:arrow", 0, 0, 0, True, 0, [], "Quiver", "Some of the arrows you shoot come straight back to your pack."),
    "coin_purse": (P, "minecraft:gold_nugget", 0, 0, 0, False, 8, [], "Coin Purse", "Trades that pay you in currency pay a little extra."),
    "waterskin": (P, "minecraft:potion", 0, 0, 0, False, 6, [("minecraft:leather", 2)], "Waterskin", "Hunger drains a quarter slower."),
    "weather_cloak": (P, "minecraft:leather_chestplate", 0, 0, 0, False, 16, [("minecraft:leather", 6)], "Weather Cloak", "You don't freeze, in powder snow or the cold."),
    "muffled_boots": (P, "minecraft:leather_boots", 0, 0, 0, False, 12, [("minecraft:string", 8)], "Muffled Boots", "Your footsteps make no vibrations, and mobs notice you a little later."),
    "pack_frame": (P, "minecraft:barrel", 0, 0, 0, False, 20, [("minecraft:iron_ingot", 4)], "Pack Frame", "Heavy loads weigh on you less."),
    "scales_and_ledger": (P, "minecraft:book", 0, 0, 0, False, 24, [("minecraft:gold_ingot", 3)], "Scales and Ledger", "Shows the value of what you hold when you trade."),
    "atlas_and_compass": (P, "minecraft:compass", 0, 0, 0, False, 32, [("minecraft:compass", 1), ("minecraft:paper", 8)], "Atlas and Compass", "A parchment map at the top of the screen records the structures you find."),
    # ---- abilities ----
    "bandages": (A, "minecraft:paper", 3, 60, 0, True, 0, [], "Bandages", "Binds your wounds and heals three hearts. Not usable at full health."),
    "throwing_knives": (A, "minecraft:iron_sword", 5, 20, 20, True, 0, [], "Throwing Knives", "Hits the first creature you are looking at, up to 20 blocks away, for three hearts."),
    "grappling_hook": (A, "minecraft:fishing_rod", 3, 45, 32, False, 24, [("minecraft:iron_ingot", 6), ("minecraft:string", 16)], "Grappling Hook", "Pulls you toward the block you are looking at, up to 32 blocks away. You float down gently after."),
    "rappelling_kit": (A, "minecraft:lead", 3, 30, 48, False, 16, [("minecraft:string", 24)], "Rappelling Kit", "Lower yourself safely down a cliff face."),
    "bola": (A, "minecraft:cobweb", 3, 40, 16, False, 14, [("minecraft:string", 6), ("minecraft:flint", 4)], "Bola", "Throw a weighted cord that roots a mob in place."),
    "smoke_bomb": (A, "minecraft:gunpowder", 2, 90, 6, False, 14, [("minecraft:gunpowder", 6), ("minecraft:coal", 2)], "Smoke Bomb", "Drops a cloud that hides you and makes mobs lose track of you."),
    "blasting_charge": (A, "minecraft:tnt", 2, 120, 3, False, 28, [("minecraft:gunpowder", 12), ("minecraft:tnt", 1)], "Blasting Charge", "Plants a charge that breaks stone in a small area."),
    "ore_survey": (A, "minecraft:raw_iron", 2, 120, 24, False, 20, [("minecraft:redstone", 8)], "Ore Survey", "Reveals nearby ore through the rock for a few seconds."),
    "glider": (A, "minecraft:feather", 2, 90, 0, False, 36, [("minecraft:phantom_membrane", 4)], "Glider", "Opens a glider that carries you down gently."),
}

os.makedirs(GEAR_DIR, exist_ok=True)
lang = {
    "msg.xenostoolbelt.no_ability": "You have no ability tool equipped.",
    "msg.xenostoolbelt.no_charges": "%s has no charges left. Rest at a camp to refill.",
    "msg.xenostoolbelt.cooling": "%s is not ready for %s more seconds.",
    "msg.xenostoolbelt.not_implemented": "%s does nothing yet.",
    "msg.xenostoolbelt.used": "%s used. Charges left: %s",
    "msg.xenostoolbelt.unknown_gear": "No gear called %s.",
    "msg.xenostoolbelt.given": "Gave %s piece(s) of gear.",
    "msg.xenostoolbelt.taken": "Took %s piece(s) of gear.",
    "msg.xenostoolbelt.equipped": "Equipped %s.",
    "msg.xenostoolbelt.unequipped": "Unequipped %s.",
    "msg.xenostoolbelt.not_owned": "You do not own %s.",
    "msg.xenostoolbelt.already_equipped": "%s is already equipped.",
    "msg.xenostoolbelt.not_equipped": "%s is not equipped.",
    "msg.xenostoolbelt.slots_full": "No free slot for %s. Unequip something first.",
    "msg.xenostoolbelt.refilled": "All charges refilled.",
    "msg.xenostoolbelt.cooldowns_reset": "All cooldowns reset.",
    "msg.xenostoolbelt.list_header": "Gear catalog (%s pieces). [x] equipped, [o] owned:",
    "msg.xenostoolbelt.info_header": "Loadout: passives %s/%s, abilities %s/%s",
    "msg.xenostoolbelt.info_ability": "- %s: %s/%s charges, ready in %ss",
}
for gid, (kind, icon, ch, cd, rng, starter, cur, items, name, desc) in GEAR.items():
    d = {"kind": kind, "icon": icon}
    if kind == A:
        d.update({"charges": ch, "cooldown_seconds": cd})
    if rng: d["range"] = rng
    if starter: d["starter"] = True
    elif cur or items:
        u = {}
        if cur: u["currency"] = cur
        if items: u["items"] = [{"item": i, "count": n} for i, n in items]
        d["unlock"] = u
    with open(f"{GEAR_DIR}/{gid}.json", "w") as f:
        json.dump(d, f, indent=2); f.write("\n")
    lang[f"gear.{NS}.{gid}"] = name
    lang[f"gear.{NS}.{gid}.desc"] = desc

# ---------------------------------------------------------------- tents
COLORS = {  # dye colour: English name
    "white": "White", "orange": "Orange", "magenta": "Magenta", "light_blue": "Light Blue",
    "yellow": "Yellow", "lime": "Lime", "pink": "Pink", "gray": "Gray", "light_gray": "Light Gray",
    "cyan": "Cyan", "purple": "Purple", "blue": "Blue", "brown": "Brown", "green": "Green",
    "red": "Red", "black": "Black",
}
RES = "src/main/resources"
for d in (f"{RES}/assets/{NS}/blockstates", f"{RES}/assets/{NS}/models/block", f"{RES}/assets/{NS}/models/item",
          f"{RES}/data/{NS}/recipe", f"{RES}/data/{NS}/loot_table/blocks", f"{RES}/data/{NS}/tags/block"):
    os.makedirs(d, exist_ok=True)

def dump(path, obj):
    with open(path, "w") as f:
        json.dump(obj, f, indent=2); f.write("\n")

def box(frm, to, tex):
    face = {"texture": tex}
    return {"from": frm, "to": to, "faces": {d: dict(face) for d in ("north", "south", "east", "west", "up", "down")}}

def tent_elements():
    # Four stepped bands, hollow, open at both ends (z). Keep in step with TentBlock.buildShape.
    els = []
    for band in range(4):
        y1, y2 = band * 3, band * 3 + 3
        lf, lt = band * 2, band * 2 + 2
        rf, rt = 16 - lt, 16 - lf
        els.append(box([lf, y1, 0], [lt, y2, 16], "#wool"))
        els.append(box([rf, y1, 0], [rt, y2, 16], "#wool"))
    els.append(box([7.4, 12, -3], [8.6, 13.2, 19], "#pole"))  # the ridge pole, sticking out at both ends
    return els

for color, label in COLORS.items():
    name = f"tent_{color}"
    dump(f"{RES}/assets/{NS}/blockstates/{name}.json", {"variants": {
        "axis=z": {"model": f"{NS}:block/{name}"},
        "axis=x": {"model": f"{NS}:block/{name}", "y": 90}}})
    dump(f"{RES}/assets/{NS}/models/block/{name}.json", {
        "parent": "minecraft:block/block",
        "textures": {"wool": f"minecraft:block/{color}_wool", "pole": "minecraft:item/stick", "particle": f"minecraft:block/{color}_wool"},
        "elements": tent_elements()})
    dump(f"{RES}/assets/{NS}/models/item/{name}.json", {"parent": f"{NS}:block/{name}"})
    dump(f"{RES}/data/{NS}/loot_table/blocks/{name}.json", {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "bonus_rolls": 0,
                   "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}"}],
                   "conditions": [{"condition": "minecraft:survives_explosion"}]}],
        "random_sequence": f"{NS}:blocks/{name}"})
    # 3 wool of one colour, 2 sticks, 1 string
    dump(f"{RES}/data/{NS}/recipe/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "misc",
        "key": {"W": {"item": f"minecraft:{color}_wool"}, "S": {"item": "minecraft:stick"}, "N": {"item": "minecraft:string"}},
        "pattern": [" W ", "SNS", "W W"],
        "result": {"id": f"{NS}:{name}", "count": 1}})
    lang[f"block.{NS}.{name}"] = f"{label} Tent"

dump(f"{RES}/data/{NS}/tags/block/tents.json", {"values": [f"{NS}:tent_{c}" for c in COLORS]})
dump(f"{RES}/data/{NS}/tags/block/camp_pieces.json", {"values": [
    "minecraft:barrel", "minecraft:chest", "minecraft:trapped_chest",
    "minecraft:crafting_table", "minecraft:furnace", "minecraft:smoker", "minecraft:blast_furnace",
    "minecraft:smithing_table", "minecraft:fletching_table", "minecraft:cartography_table", "minecraft:loom",
    "minecraft:grindstone", "minecraft:brewing_stand", "minecraft:lectern",
    "minecraft:lantern", "minecraft:soul_lantern", "#minecraft:banners", "#minecraft:beds"]})
print(len(COLORS), "tent colours written")

lang.update({
    "msg.xenostoolbelt.camp.start": "Making camp. Stand still for %s seconds...",
    "msg.xenostoolbelt.camp.progress": "Making camp %s %ss",
    "msg.xenostoolbelt.camp.cancelled": "You moved. Camp not made.",
    "msg.xenostoolbelt.camp.cannot": "Can't make camp here: %s",
    "msg.xenostoolbelt.camp.made": "Camp made. The firelight covers %s blocks and %s tent(s) count.",
    "msg.xenostoolbelt.camp.already": "This is %s's camp.",
    "msg.xenostoolbelt.camp.replaced": "Your old camp has been given up.",
    "msg.xenostoolbelt.camp.ended": "Your camp has broken up: %s.",
    "msg.xenostoolbelt.camp.gone": "That camp is gone.",
    "msg.xenostoolbelt.camp.locked": "Camp respawn is locked for %s more seconds.",
    "msg.xenostoolbelt.camp.problem.fire_out": "the campfire is not lit",
    "msg.xenostoolbelt.camp.problem.dimension": "camps can't be made in this dimension",
    "msg.xenostoolbelt.camp.problem.no_tent": "no tent of yours or your party's is inside the firelight (up to %s tents count)",
    "msg.xenostoolbelt.camp.problem.need_pieces": "it needs %s more camp piece(s) in the firelight, such as a barrel, chest, crafting or cooking station, lantern, banner or bed",
    "msg.xenostoolbelt.camp.problem.need_lodestone": "a camp here needs a lodestone and a tent inside the firelight",
    "msg.xenostoolbelt.camp.problem.too_close": "another camp is within %s blocks",
    "msg.xenostoolbelt.tent.no_camp": "This tent isn't part of a camp. Light a campfire beside it, add a camp piece, then sneak-use the fire.",
    "msg.xenostoolbelt.tent.not_counted": "This tent doesn't count toward the camp (it may be over the limit, or not your party's).",
    "msg.xenostoolbelt.tent.not_member": "This is %s's camp. Only their party can use its tents.",
    "ui.xenostoolbelt.tent.title": "Camp",
    "ui.xenostoolbelt.tent.rest": "Rest by the fire",
    "ui.xenostoolbelt.tent.rest.lore": "Refills your ability charges.",
    "ui.xenostoolbelt.tent.info": "About this camp",
    "ui.xenostoolbelt.tent.info.owner": "Made by %s",
    "ui.xenostoolbelt.tent.info.size": "Firelight covers %s blocks",
    "ui.xenostoolbelt.tent.info.pieces": "Camp pieces: %s",
    "ui.xenostoolbelt.tent.info.tents": "Tents: %s",
    "ui.xenostoolbelt.tent.show": "Show the camp edge",
    "ui.xenostoolbelt.tent.show.lore": "Makes the edge of the camp glow for a few seconds.",
    "ui.xenostoolbelt.respawn.title": "Return to camp?",
    "ui.xenostoolbelt.respawn.yes": "Return to camp",
    "ui.xenostoolbelt.respawn.yes.lore": "Dying again within %s seconds sends you to your normal spawn.",
    "ui.xenostoolbelt.respawn.no": "Stay here",
    "msg.xenostoolbelt.camp_info": "Camp at %s, made by %s: %s blocks, %s pieces, %s tent(s). %s",
    "msg.xenostoolbelt.camp_none": "No camp covers this spot.",
    "msg.xenostoolbelt.camp_forced": "Camp made.",
    "msg.xenostoolbelt.camp_ended_by_command": "Camp ended.",
    "msg.xenostoolbelt.camp_no_fire": "No lit campfire within 6 blocks.",
    "msg.xenostoolbelt.camp_unlocked": "Camp respawn lock-out cleared.",
})

# ---------------------------------------------------------------- stakes
STICK = "minecraft:item/stick"
def plane(frm, to, axis, angle, faces):
    return {"from": frm, "to": to, "shade": False,
            "rotation": {"origin": [8, 0, 8], "axis": axis, "angle": angle},
            "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#stick"} for f in faces}}
PLANES = [  # four sticks leaning out of the ground; wear removes them one by one
    plane([0, 0, 8], [16, 16, 8], "x", 22.5, ("north", "south")),
    plane([0, 0, 8], [16, 16, 8], "x", -22.5, ("north", "south")),
    plane([8, 0, 0], [8, 16, 16], "z", 22.5, ("east", "west")),
    plane([8, 0, 0], [8, 16, 16], "z", -22.5, ("east", "west")),
]
for stage, count in enumerate((4, 3, 2, 1)):
    dump(f"{RES}/assets/{NS}/models/block/stakes_{stage}.json", {
        "ambientocclusion": False,
        "textures": {"stick": STICK, "particle": STICK},
        "elements": PLANES[:count]})
dump(f"{RES}/assets/{NS}/blockstates/stakes.json", {"variants": {
    f"wear={w}": {"model": f"{NS}:block/stakes_{w}"} for w in range(4)}})
dump(f"{RES}/assets/{NS}/models/item/stakes.json", {"parent": "minecraft:item/generated", "textures": {"layer0": STICK}})
dump(f"{RES}/data/{NS}/loot_table/blocks/stakes.json", {
    "type": "minecraft:block",
    "pools": [{"rolls": 1, "bonus_rolls": 0,
               "entries": [{"type": "minecraft:item", "name": f"{NS}:stakes"}],
               "conditions": [{"condition": "minecraft:survives_explosion"}]}],
    "random_sequence": f"{NS}:blocks/stakes"})
dump(f"{RES}/data/{NS}/recipe/stakes.json", {
    "type": "minecraft:crafting_shapeless", "category": "misc",
    "ingredients": [{"item": "minecraft:stick"}] * 4 + [{"item": "minecraft:flint"}],
    "result": {"id": f"{NS}:stakes", "count": 4}})
os.makedirs(f"{RES}/data/{NS}/tags/entity_type", exist_ok=True)
dump(f"{RES}/data/{NS}/tags/entity_type/camp_exempt.json", {"values": [
    "minecraft:ender_dragon", "minecraft:wither", "minecraft:warden", "minecraft:elder_guardian"]})
lang["block.xenostoolbelt.stakes"] = "Stakes"
lang.update({
    "msg.xenostoolbelt.safe.dropped": "You attacked something. Your camp's protection drops for %s seconds.",
    "msg.xenostoolbelt.safe.back": "Your camp's protection is back.",
})
print("stakes written")

# ---------------------------------------------------------------- step 4: replantable crops, loadout menu text
dump(f"{RES}/data/{NS}/tags/block/replantable_crops.json", {"values": [
    "minecraft:wheat", "minecraft:carrots", "minecraft:potatoes", "minecraft:beetroots", "minecraft:nether_wart"]})
lang.update({
    "ui.xenostoolbelt.tent.loadout": "Loadout",
    "ui.xenostoolbelt.tent.loadout.lore": "Choose your gear and unlock more.",
    "ui.xenostoolbelt.loadout.title": "Loadout",
    "ui.xenostoolbelt.loadout.header": "Your loadout",
    "ui.xenostoolbelt.loadout.header.passives": "Passives: %s / %s",
    "ui.xenostoolbelt.loadout.header.abilities": "Ability tools: %s / %s",
    "ui.xenostoolbelt.loadout.header.hint": "Gear can only be changed at a camp.",
    "ui.xenostoolbelt.loadout.prev": "Previous page",
    "ui.xenostoolbelt.loadout.next": "Next page",
    "ui.xenostoolbelt.loadout.back": "Back to the camp menu",
    "ui.xenostoolbelt.loadout.ability": "Ability tool: %s charges, %s second cooldown",
    "ui.xenostoolbelt.loadout.passive": "Passive: works while equipped",
    "ui.xenostoolbelt.loadout.no_effect": "This gear doesn't do anything yet.",
    "ui.xenostoolbelt.loadout.click_unequip": "Equipped. Click to unequip.",
    "ui.xenostoolbelt.loadout.click_equip": "Click to equip.",
    "ui.xenostoolbelt.loadout.locked": "Locked. Cost:",
    "ui.xenostoolbelt.loadout.click_unlock": "Click to unlock.",
    "ui.xenostoolbelt.loadout.free": "Free",
    "ui.xenostoolbelt.loadout.confirm.title": "Unlock %s?",
    "ui.xenostoolbelt.loadout.confirm.yes": "Unlock",
    "ui.xenostoolbelt.loadout.confirm.no": "Cancel",
    "ui.xenostoolbelt.loadout.confirm.can": "Click to pay.",
    "ui.xenostoolbelt.loadout.confirm.cannot": "You can't afford this yet.",
    "msg.xenostoolbelt.loadout.not_in_camp": "You can only change your gear in your camp.",
    "msg.xenostoolbelt.loadout.unlocked": "%s unlocked.",
    "msg.xenostoolbelt.loadout.cannot_afford": "You can't afford %s.",
    "msg.xenostoolbelt.slots_full": "No free slot for %s. Unequip something first.",
})

# ---------------------------------------------------------------- step 5: ability key and tools
lang.update({
    "key.xenostoolbelt.ability": "Use ability",
    "key.categories.xenostoolbelt": "Xenos Toolbelt",
    "msg.xenostoolbelt.ability.not_hurt": "You are not hurt.",
    "msg.xenostoolbelt.ability.no_target": "No target in sight.",
    "msg.xenostoolbelt.ability.nothing_to_hook": "Nothing in reach to hook.",
})

# ---------------------------------------------------------------- step 6: atlas
os.makedirs(f"{RES}/data/{NS}/tags/worldgen/structure", exist_ok=True)
dump(f"{RES}/data/{NS}/tags/worldgen/structure/atlas_ignore.json", {"values": [
    "minecraft:mineshaft", "minecraft:mineshaft_mesa", "minecraft:buried_treasure", "minecraft:nether_fossil",
    "minecraft:ruined_portal", "minecraft:ruined_portal_desert", "minecraft:ruined_portal_jungle",
    "minecraft:ruined_portal_mountain", "minecraft:ruined_portal_nether", "minecraft:ruined_portal_ocean",
    "minecraft:ruined_portal_swamp"]})
lang.update({
    "msg.xenostoolbelt.atlas.marked": "Atlas: %s marked.",
    "atlas.xenostoolbelt.nearest": "%s, %s blocks",
    "atlas.xenostoolbelt.cat.village": "Village",
    "atlas.xenostoolbelt.cat.outpost": "Outpost",
    "atlas.xenostoolbelt.cat.mansion": "Mansion",
    "atlas.xenostoolbelt.cat.sea": "Sea ruin",
    "atlas.xenostoolbelt.cat.temple": "Temple",
    "atlas.xenostoolbelt.cat.fort": "Fortress",
    "atlas.xenostoolbelt.cat.deep": "Deep ruin",
    "atlas.xenostoolbelt.cat.other": "Place of interest",
})

with open(LANG, "w") as f:
    json.dump(lang, f, indent=2, ensure_ascii=False); f.write("\n")
print(len(GEAR), "gear files written")
