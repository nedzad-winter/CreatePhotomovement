#!/usr/bin/env python3
"""Builds two small worlds for checks that need human eyes (Minecraft 1.21.1).

    python tools/showcase/make_check_worlds.py

"CPM Check Shaft"     solar generators side by side, all turned by a generator behind
                      them. Some are covered. Their shafts must look like the open one's.
"CPM Check Windmill"  a running solar windmill 400 blocks from the spawn point. It is
                      unloaded until you fly there, and must be turning when you arrive.

Like the other scripts here this writes a level.dat and a data pack; the game builds the
rest when the world is first opened. See make_showcase_world.py for how that works.

Options:
    --template NAME   save to take level.dat from, or a full path (default: New World)
    --out DIR         saves folder to write into (default: the dev client's)
"""
import argparse
import json
import os
import shutil
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_showcase_world as base  # noqa: E402  (level.dat copy)

MOD = base.MOD
NS = "cpm_check"
Y = -60                 # the height blocks stand on in a default superflat world
MILL_Z = -400           # the windmill; the player starts at z = 0


def text(x, y, z, title, lines=(), scale=1.0):
    parts = [{"text": title, "color": "gold", "bold": True}]
    parts += [{"text": "\n" + line, "color": "white", "bold": False} for line in lines]
    raw = json.dumps(parts).replace("\\", "\\\\").replace("'", "\\'")
    return (f"summon minecraft:text_display {x} {y} {z} {{Tags:[\"{NS}\"],billboard:\"vertical\","
            f"alignment:\"center\",line_width:400,text:'{raw}',transformation:{{left_rotation:[0f,0f,0f,1f],"
            f"right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[{scale}f,{scale}f,{scale}f]}}}}")


def message(*parts):
    return "tellraw @a " + json.dumps(list(parts))


def button(label, command):
    return {"text": f"[{label}] ", "color": "aqua",
            "clickEvent": {"action": "run_command", "value": command}}


COMMON = ["weather clear", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false",
          "gamerule doMobSpawning false", "difficulty peaceful"]


# ---------------------------------------------------------------- the shaft

def shaft_world():
    """Each sample is a generator with an advanced one behind it, on the same shaft."""
    samples = [
        ("Open sky", "for comparison", "solar_generator", None),
        ("Covered by stone", "", "solar_generator", "minecraft:stone"),
        ("Covered by a carpet", "", "solar_generator", "minecraft:red_carpet"),
        ("Advanced, covered", "", "adv_solar_generator", "minecraft:stone"),
    ]
    out = [f"fill -9 {Y - 1} -5 9 {Y - 1} 8 minecraft:smooth_quartz"]
    for i, (title, note, block, cover) in enumerate(samples):
        x = -6 + i * 4
        out.append(f"setblock {x} {Y + 1} 0 {MOD}:{block}[axis=z]")
        if cover:
            out.append(f"setblock {x} {Y + 2} 0 {cover}")
        out.append(f"setblock {x} {Y + 1} -1 {MOD}:adv_solar_generator[axis=z]")
        out.append(text(x + 0.5, Y + 0.1, 1.6, title, [note] if note else [], 0.7))
    out.append(text(0.5, Y + 4, -2, "Check: shaft of a covered generator", [
        "A generator behind each block turns its shaft.",
        "All four shafts must turn at the same speed and be equally bright.",
    ], 1.1))
    out += COMMON + ["time set 6000", f"tp @a 0.5 {Y} 5.5 180 0",
                     message({"text": "Look at the shaft ends facing you.", "color": "gold"})]
    return {"name": "CPM Check Shaft", "spawn": (0, Y, 5), "load": [(-16, -16, 16, 16)], "build": out}


# ---------------------------------------------------------------- the windmill

def windmill(x, bearing, sail):
    """Bearing facing south with 7x7 sails, driving a fan through a stress gauge."""
    y, z = Y + 5, MILL_Z
    return [
        f"fill {x - 3} {y - 3} {z + 1} {x + 3} {y + 3} {z + 1} {sail}[facing=south]",
        f"setblock {x} {y} {z - 1} create:stressometer[facing=up,axis_along_first=false]",
        f"setblock {x} {y} {z - 2} create:encased_fan[facing=north]",
        # QueueAssembly makes the bearing assemble by itself, without a right-click.
        f"setblock {x} {y} {z} {bearing}[facing=south]{{QueueAssembly:1b}}",
    ]


def windmill_world():
    out = [f"fill -14 {Y - 1} {MILL_Z - 6} 14 {Y - 1} {MILL_Z + 12} minecraft:smooth_quartz"]
    out += windmill(-6, f"{MOD}:solar_windmill_bearing", f"{MOD}:solar_sail")
    out += windmill(6, "create:windmill_bearing", "create:white_sail")
    out += [
        text(-5.5, Y + 0.3, MILL_Z + 3, "Solar windmill", ["must be turning when you arrive"], 1.2),
        text(6.5, Y + 0.3, MILL_Z + 3, "Create's windmill", ["for comparison"], 1.2),
        text(0.5, Y + 3, -6, "Check: windmill that was unloaded", [
            "The windmill stands 400 blocks ahead and is not loaded.",
            "Fly there along the yellow road (double-tap space).",
            "It must be turning when you arrive.",
            "Then leave the world, open it again and look once more.",
        ], 1.1),
        f"fill -1 {Y - 1} {MILL_Z + 13} 1 {Y - 1} -8 minecraft:yellow_concrete",
    ]
    out += COMMON + ["time set 6000", f"tp @a 0.5 {Y} 0.5 180 0",
                     f"schedule function {NS}:release 200t",
                     message({"text": "Building the windmill, please wait 10 seconds ...", "color": "gray"})]
    release = ["forceload remove all", f"function {NS}:menu"]
    menu = [message({"text": "Ready. Follow the yellow road. ", "color": "gold"},
                    button("Back to start", f"/tp @s 0.5 {Y} 0.5 180 0"),
                    button("Jump to windmill", f"/tp @s 0.5 {Y} {MILL_Z + 11} 180 -15"),
                    button("Show this again", f"/function {NS}:menu"))]
    return {"name": "CPM Check Windmill", "spawn": (0, Y, 0),
            "load": [(-32, MILL_Z - 16, 32, 16)], "build": out, "release": release, "menu": menu}


# ---------------------------------------------------------------- writing

def functions(world):
    files = {
        "load": [f"scoreboard objectives add {NS} dummy",
                 f"execute unless score #built {NS} matches 1 run function {NS}:start"],
        "start": [f"forceload add {x1} {z1} {x2} {z2}" for x1, z1, x2, z2 in world["load"]]
                 + [f"schedule function {NS}:build 100t"],
        "build": [f"kill @e[type=minecraft:text_display,tag={NS}]"] + world["build"]
                 + [f"scoreboard players set #built {NS} 1"],
    }
    if "release" in world:
        files["release"], files["menu"] = world["release"], world["menu"]
    else:
        files["build"].append("forceload remove all")
    return files


def write_world(world, template, out):
    folder = os.path.join(out, world["name"])
    if os.path.exists(folder):
        shutil.rmtree(folder)
    base.write_level_dat(template, folder, world["spawn"], world_name=world["name"])
    pack = os.path.join(folder, "datapacks", NS)
    fn = os.path.join(pack, "data", NS, "function")
    tags = os.path.join(pack, "data", "minecraft", "tags", "function")
    os.makedirs(fn)
    os.makedirs(tags)
    with open(os.path.join(pack, "pack.mcmeta"), "w", newline="\n") as f:
        json.dump({"pack": {"pack_format": 48, "description": world["name"]}}, f, indent=2)
    with open(os.path.join(tags, "load.json"), "w", newline="\n") as f:
        json.dump({"values": [f"{NS}:load"]}, f, indent=2)
    for name, lines in functions(world).items():
        with open(os.path.join(fn, name + ".mcfunction"), "w", newline="\n", encoding="utf-8") as f:
            f.write("\n".join(lines) + "\n")
    print(f"Wrote {folder}")


def main():
    repo = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--template", default="New World")
    parser.add_argument("--out", default=os.path.join(repo, "neoforge", "1211", "run", "saves"))
    args = parser.parse_args()
    template = os.path.join(args.out, args.template)
    if not os.path.isfile(os.path.join(template, "level.dat")):
        sys.exit(f"No level.dat in {template}. Create any superflat 1.21.1 world once, or pass --template.")
    for world in (shaft_world(), windmill_world()):
        write_world(world, template, args.out)


if __name__ == "__main__":
    main()
