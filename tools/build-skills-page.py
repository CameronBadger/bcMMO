#!/usr/bin/env python3
"""Rebuilds docs/SKILLS.md from data/skills/, so no figure on that page can drift.

Run it from anywhere: python -I tools/build-skills-page.py
The perk values are computed by a faithful copy of Perk.valueAt, which is the same
formula the mod itself uses, so the page and the game cannot disagree.
"""
import io, json, glob, os, math, collections

import pathlib
BASE = str(pathlib.Path(__file__).resolve().parent.parent) + os.sep
ORDER = ["mining", "excavation", "woodcutting", "herbalism", "fishing", "smithing",
         "alchemy", "swords", "axes", "maces", "archery", "acrobatics"]

def load(s):
    return json.load(io.open(os.path.join(BASE, "data", "skills", "%s.json" % s), encoding="utf-8"))

def clean(d):
    return {k: v for k, v in d.items() if not str(k).startswith("_")}

def short(i):
    return i.split(":", 1)[-1].replace("_", " ")

def unlock_of(p):
    if p.get("unlocked_at") is not None:
        return int(p["unlocked_at"])
    ranks = p.get("ranks") or []
    return int(min(r["level"] for r in ranks)) if ranks else 1

def value_at(p, level):
    """A faithful copy of Perk.valueAt, so this page and the game cannot disagree."""
    if p.get("unlocked_at") is not None and level < p["unlocked_at"]:
        return 0.0
    ranks = sorted(p.get("ranks") or [], key=lambda r: r["level"])
    curve = p.get("curve") or {}
    knee = curve.get("knee")
    if ranks:
        v = 0.0
        for r in ranks:
            if level >= r["level"]:
                v = r["value"]
    elif p.get("asymptotic"):
        half = p["asymptotic"]["half_point"]
        v = 100.0 * level / (level + half)
    elif knee:
        if level <= knee["level"]:
            v = knee["value"] * level / knee["level"]
        else:
            v = knee["value"] + curve.get("tail_per_1000_levels", 0.0) * (level - knee["level"]) / 1000.0
        if curve.get("floor") is not None:
            v = max(v, curve["floor"])
    else:
        return None
    stop = (p.get("hard_stop") or {}).get("value")
    if stop is not None:
        v = min(v, stop)
    return v

UNITS = {
    "percent_chance": "% chance", "percent": "%",
    "percent_damage_reduction": "% less damage taken",
    "percent_extra_damage": "% extra damage", "flat_damage": "extra damage",
    "blocks_of_radius": "block radius", "blocks_of_reach": "blocks of reach",
    "block_types": "block types", "blocks": "blocks", "seconds": "seconds",
    "levels": "levels", "hearts": "hearts", "on_or_off": "",
    "percent_of_vanilla": "%", "health_points": "health points",
    "enchantment_levels": "enchantment levels", "blocks_per_swing": "blocks a swing",
    "experience_points_per_item": "extra XP an item",
    "experience_levels_per_enchantment_level": "levels per rank of the enchantment",
}

def num(v):
    if v is None:
        return "-"
    return "%g" % (round(v, 2))

def span(p):
    unit = UNITS.get(p.get("unit", ""), p.get("unit", "").replace("_", " "))
    lo, hi = value_at(p, unlock_of(p)), value_at(p, 1000)
    if lo is None:
        return "on, from here up"
    if abs((hi or 0) - lo) < 0.005:
        return ("%s %s" % (num(lo), unit)).strip()
    return ("%s to %s %s" % (num(lo), num(hi), unit)).strip()

def duration_words(dur, unlock):
    if not isinstance(dur, dict):
        return "%s sec" % dur
    base = dur.get("base_seconds", 0)
    per = dur.get("seconds_per_levels", 0) or 1
    cap = dur.get("levels_counted_max", 1000)
    top = dur.get("max")
    at_unlock = base + math.floor(min(unlock, cap) / per)
    at_1000 = base + math.floor(min(1000, cap) / per)
    if top is not None:
        at_unlock, at_1000 = min(at_unlock, top), min(at_1000, top)
    return "%g to %g sec" % (at_unlock, at_1000)

out = []
w = out.append
w("# What every skill does")
w("")
w("The twelve skills, what raises each one, and exactly what every level unlocks.")
w("")
w("**Generated from the files in `data/skills/`, which are the only place any of these numbers")
w("live.** The value column is computed by the same formula the mod itself uses, so this page and")
w("the game cannot drift apart. If a figure here ever disagrees with the game, the file is right")
w("and this page is stale - regenerate it rather than editing it.")
w("")
w("**There is no level cap.** Every value is quoted at the level it unlocks and again at level")
w("1000, which is the level the pacing is built around. Past 1000 a perk either holds at its last")
w("rank or keeps creeping up a slow tail forever.")
w("")
w("In game, `/skills` prints your own levels and `/skills hits on` adds a running commentary of")
w("every perk that fires, which is the quickest way to see whether something is working.")
w("")

w("## The twelve at a glance")
w("")
w("| Skill | What raises it | XP a level | First unlock |")
w("|---|---|---|---|")
RAISED_BY = {
    "mining": "breaking stone and ore with a pickaxe",
    "excavation": "digging with a shovel",
    "woodcutting": "felling logs with an axe",
    "herbalism": "harvesting crops and plants",
    "fishing": "reeling in a catch",
    "smithing": "crafting, smelting and anvil work",
    "alchemy": "brewing",
    "swords": "damage dealt and kills with a sword",
    "axes": "damage dealt and kills with an axe",
    "maces": "damage dealt and kills with a mace",
    "archery": "damage dealt and kills with a bow or crossbow",
    "acrobatics": "surviving falls and being hit",
}
for s in ORDER:
    d = load(s)
    unlocks = [unlock_of(p) for p in d.get("perks", [])]
    if d.get("active_ability"):
        unlocks.append(int(d["active_ability"].get("unlocked_at", 1)))
    w("| **%s** | %s | %s | level %s |"
      % (d["display_name"], RAISED_BY[s], "{:,}".format(int(d["xp"]["base"])),
         min(unlocks) if unlocks else "-"))
w("")
w("One level is meant to be the same amount of work in every skill: roughly twenty-four minutes of")
w("doing nothing else, which puts level 1000 at about four hundred hours of total play.")
w("")

for s in ORDER:
    d = load(s)
    xp = d["xp"]
    w("---")
    w("")
    w("## %s" % d["display_name"])
    w("")
    w("> %s" % d.get("description", "").replace("\n", " "))
    w("")
    w("**Raising it.** %s experience a level, which is about %.1f levels an hour when this is what"
      % ("{:,}".format(int(xp["base"])), xp["estimated_xp_per_hour"] / xp["base"]))
    w("you are doing. Where that rate comes from: %s." % xp.get("rate_basis", "unstated"))
    w("")

    sources, actions = clean(xp.get("sources", {})), clean(xp.get("action_values", {}))
    if sources:
        byval = collections.defaultdict(list)
        for b, v in sources.items():
            byval[v].append(short(b))
        w("| XP a block | What |")
        w("|---|---|")
        for v in sorted(byval, reverse=True):
            names = sorted(byval[v])
            shown = ", ".join(names[:12])
            if len(names) > 12:
                shown += ", and %d more" % (len(names) - 12)
            w("| %g | %s |" % (v, shown))
        w("")
    if actions:
        w("| XP an action | What |")
        w("|---|---|")
        for n, v in sorted(actions.items(), key=lambda kv: -kv[1]):
            w("| %g | %s |" % (v, n.replace("_", " ")))
        w("")
    if xp.get("per_damage_point"):
        w("**%g experience for every point of damage you deal**, so a tough mob pays more than a"
          % xp["per_damage_point"])
        w("weak one without anything having to list it.")
        w("")
    mult = clean(xp.get("target_multipliers", {}))
    if mult:
        byval = collections.defaultdict(list)
        for mob, v in mult.items():
            byval[v].append(short(mob))
        w("| Paid | Against |")
        w("|---|---|")
        for v in sorted(byval, reverse=True):
            names = sorted(byval[v])
            shown = ", ".join(names[:12])
            if len(names) > 12:
                shown += ", and %d more" % (len(names) - 12)
            w("| x%g | %s |" % (v, shown))
        w("")

    fading = clean(xp.get("fading_sources", {}))
    if fading:
        w("**Fades as the skill grows:** %s."
          % "; ".join("%s is worth half at level %d" % (short(b), int(v["half_value_at_level"]))
                      for b, v in sorted(fading.items())))
        w("")
    denied = xp.get("denied_sources")
    if denied:
        keys = sorted(clean(denied)) if isinstance(denied, dict) else list(denied)
        if keys:
            w("**Pays nothing at all:** %s." % ", ".join(short(str(k)).replace("_", " ") for k in keys))
            w("")
    limits = clean(xp.get("payout_limits", {}))
    if limits:
        bits = []
        for k, v in limits.items():
            if isinstance(v, dict):
                caps = []
                if "cooldown_ticks" in v:
                    caps.append("once every %g ticks" % v["cooldown_ticks"])
                if "max_per_minute" in v:
                    caps.append("at most %g times a minute" % v["max_per_minute"])
                bits.append("%s pays %s" % (k.replace("_", " "), " and ".join(caps)))
            else:
                bits.append("%s %s" % (k.replace("_", " "), v))
        w("**Rate limited:** %s." % "; ".join(bits))
        w("")
    if sources:
        w("**A block you placed pays %s.**"
          % ("nothing, so a generator farm is not mining"
             if xp.get("natural_blocks_only") else "in full, the same as a natural one"))
        w("")

    rows = []
    ab = d.get("active_ability")
    if ab:
        lvl = int(ab.get("unlocked_at", 1))
        rows.append((lvl, "%s *(active ability)*" % ab["name"],
                     "%s, %s sec cooldown" % (duration_words(ab.get("duration"), lvl),
                                              ab.get("cooldown_seconds", "?"))))
    for p in d.get("perks", []):
        rows.append((unlock_of(p), p["name"], span(p)))
    for m in d.get("milestones", []):
        rows.append((int(m["level"]), m["name"], "*announced, not built*"))

    w("### What each level unlocks")
    w("")
    w("| Level | Unlock | At that level, then at 1000 |")
    w("|---|---|---|")
    for lvl, name, val in sorted(rows, key=lambda r: (r[0], r[1])):
        w("| **%d** | %s | %s |" % (lvl, name, val))
    w("")

    if ab:
        w("**%s** (level %d) - %s"
          % (ab["name"], int(ab.get("unlocked_at", 1)), ab.get("effect", "").replace("\n", " ")))
        w("")
        w("> Armed by: %s Then it lasts %s and cannot be used again for %s seconds."
          % (ab.get("trigger", "a right-click").rstrip(".") + ".",
             duration_words(ab.get("duration"), int(ab.get("unlocked_at", 1))),
             ab.get("cooldown_seconds", "?")))
        w("")
    for p in sorted(d.get("perks", []), key=unlock_of):
        if p.get("notes"):
            w("**%s** (level %d) - %s" % (p["name"], unlock_of(p), p["notes"].replace("\n", " ")))
            w("")
            stop = (p.get("hard_stop") or {}).get("value")
            if stop is not None:
                w("> Never passes %g %s, whatever your level. %s"
                  % (stop, UNITS.get(p.get("unit", ""), p.get("unit", "")),
                     (p.get("hard_stop") or {}).get("reason", "")))
                w("")
    for m in d.get("milestones", []):
        w("**%s** (level %d) - **announced and not built.** %s"
          % (m["name"], int(m["level"]), m.get("effect", "").replace("\n", " ")))
        w("")

path = os.path.join(BASE, "docs", "SKILLS.md")
with io.open(path, "w", encoding="utf-8", newline="\n") as f:
    f.write("\n".join(out).rstrip() + "\n")
print("wrote docs/SKILLS.md:", len(out), "lines")
