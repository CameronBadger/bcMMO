// Build the player wiki pages from the skill data files, so no number a player reads
// can drift from the number the mod runs on.
//
//   node tools/build-wiki.mjs            all skills
//   node tools/build-wiki.mjs mining     one skill
//
// Writes wiki/content/skills/<skill>.md, which Quartz renders into the wiki.
//
// Everything here is written for a player. Design reasoning stays in docs/ and in the
// data files; it is deliberately filtered out on the way to the page. See stripRationale.

import fs from 'node:fs';
import path from 'node:path';

const ROOT = process.cwd();
const SKILLS_DIR = path.join(ROOT, 'data', 'skills');
const OUT_DIR = path.join(ROOT, 'wiki', 'content', 'skills');

const ORDER = ['mining', 'woodcutting', 'excavation', 'herbalism', 'fishing',
               'swords', 'axes', 'archery', 'maces', 'acrobatics', 'alchemy', 'smithing'];

const GATHERING = new Set(['mining', 'woodcutting', 'excavation', 'herbalism', 'fishing']);
const COMBAT = new Set(['swords', 'axes', 'archery', 'maces']);

/* ------------------------------------------------------------------ text */

/** minecraft:deepslate_coal_ore -> Deepslate coal ore ; #minecraft:coal_ores -> Coal ores (any kind) */
const NAMED_TAGS = {
  '#minecraft:mineable/pickaxe': 'anything a pickaxe mines',
  '#minecraft:mineable/axe': 'anything an axe cuts',
  '#minecraft:mineable/shovel': 'anything a shovel digs',
  '#minecraft:mineable/hoe': 'anything a hoe harvests',
  '#minecraft:needs_iron_tool': 'blocks that need an iron tool or better',
  '#minecraft:needs_diamond_tool': 'blocks that need a diamond tool or better',
  '#minecraft:needs_stone_tool': 'blocks that need a stone tool or better',
  '#minecraft:base_stone_overworld': 'ordinary overworld stone',
};
function prettyBlock(id) {
  if (NAMED_TAGS[id]) return NAMED_TAGS[id];
  const tag = id.startsWith('#');
  const bare = id.replace(/^#/, '').replace(/^minecraft:/, '').replace(/^mineable\//, '');
  const words = bare.replace(/_/g, ' ');
  const cap = words.charAt(0).toUpperCase() + words.slice(1);
  return tag ? cap + ' (any kind)' : cap;
}

function num(n) {
  return Math.round(n).toLocaleString('en-US');
}

/**
 * Notes in the data argue the design as well as describe the behaviour, because they were
 * written for review. A player wants the behaviour only, so sentences that exist to defend
 * the choice are dropped here.
 *
 * This is a stopgap. The clean fix is a short `player_note` on each perk in the data;
 * once that exists, this function goes away and the page uses it directly.
 */
const RATIONALE = [
  'this server', 'mcmmo', 'vanilla', 'duplicat', 'nothing in the game', 'on purpose',
  'deliberately', 'the point', 'server owner', 'which is why', 'worth nothing',
];
function stripRationale(notes) {
  if (!notes) return '';
  const sentences = notes.match(/[^.!?]+[.!?]+(\s|$)/g) || [notes];
  const kept = sentences.filter(s => !RATIONALE.some(m => s.toLowerCase().includes(m)));
  return (kept.length ? kept : sentences.slice(0, 1)).join('').trim();
}

/* ------------------------------------------------------------------ maths */

/** Cost of one level, which is flat while growth is zero. */
function levelCost(xp, level) {
  return xp.base * Math.pow(level, xp.growth || 0);
}

/** Minutes of play one level costs at the skill's own measured rate. */
function minutesPerLevel(xp, level) {
  return 60 * levelCost(xp, level) / xp.estimated_xp_per_hour;
}

/** Perk value at a level. Mirrors Perk.valueAt in the mod. */
function perkValueAt(perk, level) {
  if (perk.unlocked_at && level < perk.unlocked_at) return 0;
  let v;
  if (perk.ranks && perk.ranks.length) {
    v = 0;
    for (const r of perk.ranks) if (level >= r.level) v = r.value;
  } else if (perk.curve && perk.curve.asymptotic_half_point) {
    v = 100 * level / (level + perk.curve.asymptotic_half_point);
  } else if (perk.curve && perk.curve.knee) {
    const { level: kl, value: kv } = perk.curve.knee;
    v = level <= kl ? kv * level / kl
                    : kv + (perk.curve.tail_per_1000_levels || 0) * (level - kl) / 1000;
    if (perk.curve.floor != null) v = Math.max(v, perk.curve.floor);
  } else {
    return NaN;
  }
  if (perk.hard_stop) v = Math.min(v, perk.hard_stop.value);
  return v;
}

function unitLabel(perk, value) {
  const u = perk.unit || '';
  if (u === 'blocks') return num(value) + ' blocks';
  if (u === 'blocks_of_radius') return num(value) + ' blocks';
  if (u === 'blocks_of_reach') return num(value) + ' blocks';
  if (u === 'block_types') return num(value) + ' types';
  if (u === 'percent') return value.toFixed(0) + '%';
  if (u === 'percent_chance') return value.toFixed(0) + '% chance';
  if (u === 'percent_of_vanilla') return '+' + value.toFixed(0) + '% damage';
  if (u === 'seconds') return value.toFixed(1) + ' seconds';
  if (u === 'on_or_off') return 'on';
  return num(value);
}

/* ------------------------------------------------------------------ page */

function xpTable(xp) {
  const rows = Object.entries(xp.sources || {})
    .filter(([k]) => !k.startsWith('_'))
    .sort((a, b) => b[1] - a[1]);
  if (!rows.length) return '';

  const fading = xp.fading_sources || {};
  let out = '| What you break or do | XP each | Holds its value |\n|---|---:|---|\n';
  for (const [id, value] of rows) {
    const fade = fading[id];
    const note = fade
      ? 'Halves by level ' + num(fade.half_value_at_level)
      : 'Always';
    out += `| ${prettyBlock(id)} | ${num(value)} | ${note} |\n`;
  }
  return out;
}

function perkSection(perk, xp) {
  let out = `### ${perk.name}\n\n`;

  const body = stripRationale(perk.notes);
  if (body) out += body + '\n\n';

  const unlock = perk.unlocked_at || (perk.ranks && perk.ranks.length ? perk.ranks[0].level : 1);
  out += `**Unlocks at level ${num(unlock)}.**\n\n`;

  if (perk.shape === 'switch') {
    out += 'Once unlocked it is simply on, and it does not grow with level.\n\n';
  } else if (perk.ranks && perk.ranks.length) {
    out += '| Level | ' + (perk.unit === 'block_types' ? 'Types you may name' : 'Strength') + ' |\n|---:|---|\n';
    for (const r of perk.ranks) {
      const rnote = stripRationale(r.note);
      out += `| ${num(r.level)} | ${unitLabel(perk, r.value)}${rnote ? ' — ' + rnote : ''} |\n`;
    }
    out += '\n';
  } else if (perk.curve) {
    const marks = [unlock, 100, 250, 500, 1000, 2000].filter((v, i, a) => v >= unlock && a.indexOf(v) === i);
    out += '| Level | Strength |\n|---:|---|\n';
    for (const l of marks) out += `| ${num(l)} | ${unitLabel(perk, perkValueAt(perk, l))} |\n`;
    out += '\n';
  }

  if (perk.applies_to && perk.applies_to.length) {
    out += 'Works on ' + perk.applies_to.map(prettyBlock).join(', ') + '.\n\n';
  }
  if (perk.excludes && perk.excludes.length) {
    out += 'Never works on ' + perk.excludes.map(prettyBlock).join(', ') + '.\n\n';
  }
  if (perk.hard_stop) {
    out += `> [!warning] Hard ceiling\n> It never goes above ${unitLabel(perk, perk.hard_stop.value)}, however high the level.\n\n`;
  }
  if (perk.own_blast_damage_reduction_percent) {
    out += `Explosions you set off yourself do ${perk.own_blast_damage_reduction_percent}% less damage to you.\n\n`;
  }
  if (perk.cooldown_ticks) {
    out += `It can fire at most once every ${(perk.cooldown_ticks / 20).toFixed(0)} seconds.\n\n`;
  }
  return out;
}

function abilitySection(a) {
  let out = `## Active ability: ${a.name}\n\n`;
  out += `${a.effect.split('.')[0]}.\n\n`;
  out += `**Unlocks at level ${num(a.unlocked_at)}.**\n\n`;
  out += `- **How to use it:** ${a.trigger}\n`;
  if (a.duration) {
    const at = l => Math.min(
      a.duration.base_seconds + Math.floor(Math.min(l, a.duration.levels_counted_max) / a.duration.seconds_per_levels),
      a.duration.max);
    out += `- **How long it lasts:** ${at(a.unlocked_at)} seconds at level ${num(a.unlocked_at)}, ${at(1000)} seconds at level 1000, never more than ${a.duration.max}.\n`;
  }
  if (a.cooldown_seconds) {
    out += `- **Cooldown:** ${a.cooldown_seconds / 60} minutes between uses.\n`;
  }
  out += '\n';
  return out;
}

function buildPage(s) {
  const xp = s.xp || {};
  const tags = ['skill', GATHERING.has(s.skill) ? 'gathering' : COMBAT.has(s.skill) ? 'combat' : 'crafting'];

  let out = `---\ntitle: ${s.display_name}\ntags:\n${tags.map(t => '  - ' + t).join('\n')}\n---\n\n`;

  out += stripRationale(s.description) + '\n\n';

  out += '## At a glance\n\n';
  out += '| | |\n|---|---|\n';
  out += `| One level costs | ${num(levelCost(xp, 1))} XP |\n`;
  out += `| A typical hour earns | ${num(xp.estimated_xp_per_hour)} XP, about ${(xp.estimated_xp_per_hour / levelCost(xp, 1)).toFixed(1)} levels |\n`;
  out += `| One level is worth | about ${Math.round(minutesPerLevel(xp, 1))} minutes of play |\n`;
  // Computed, not the intended_hours_to_knee figure: that is the design target, and a skill
  // whose cost has been retuned no longer matches it. Herbalism is the first such skill.
  out += `| Level 1000 takes | about ${num(Math.round(1000 * levelCost(xp, 1) / xp.estimated_xp_per_hour))} hours |\n`;
  out += `| Perks | ${(s.perks || []).length}${s.active_ability ? ', plus one active ability' : ''} |\n\n`;

  const sorted = Object.entries(xp.sources || {}).sort((a, b) => b[1] - a[1]);
  if (sorted.length) {
    out += `> [!tip] Fastest XP\n> ${sorted.slice(0, 3).map(([k, v]) => `**${prettyBlock(k)}** at ${num(v)} XP`).join(', ')}.\n\n`;
    out += '## What earns XP\n\n' + xpTable(xp) + '\n';
    if (xp.fading_sources && Object.keys(xp.fading_sources).filter(k => !k.startsWith('_')).length) {
      out += 'A fading block is worth half at the level shown, a third at twice that level, and a little for ever after, so the cheap blocks stop carrying the skill as you climb.\n\n';
    }
  }

  if ((s.perks || []).length) {
    out += '## Perks\n\n';
    for (const p of s.perks) out += perkSection(p, xp);
  }

  if (s.active_ability) out += abilitySection(s.active_ability);

  out += '## How levelling works\n\n';
  out += `Every level of ${s.display_name} costs the same ${num(levelCost(xp, 1))} XP, so your level is a straight measure of the hours you have put in. There is no soft cap and no reset.\n`;

  return out;
}

/* ------------------------------------------------------------------ main */

const wanted = process.argv.slice(2).length ? process.argv.slice(2) : ORDER;
fs.mkdirSync(OUT_DIR, { recursive: true });
for (const id of wanted) {
  const s = JSON.parse(fs.readFileSync(path.join(SKILLS_DIR, id + '.json'), 'utf8'));
  const file = path.join(OUT_DIR, id + '.md');
  fs.writeFileSync(file, buildPage(s));
  console.log('wrote ' + path.relative(ROOT, file));
}
