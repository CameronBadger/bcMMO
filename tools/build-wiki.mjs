// Build the player wiki pages from the skill data files, so no number a player reads
// can drift from the number the mod runs on.
//
//   node tools/build-wiki.mjs            all skills
//   node tools/build-wiki.mjs mining     one skill
//   node tools/build-wiki.mjs --check    write nothing; fail if a page is out of date
//
// The skill list is read from data/skills/, not kept here, so a skill cannot exist
// without a page. --check is what the publish workflow runs: it prints the diff it
// objected to, because a stale figure can only be judged by reading what moved.
//
// Writes wiki/content/skills/<skill>.md, which Quartz renders into the wiki.
//
// Everything here is written for a player. Design reasoning stays in docs/ and in the
// data files; it is deliberately filtered out on the way to the page. See stripRationale.

import fs from 'node:fs';
import path from 'node:path';
import url from 'node:url';

// Anchored to this file, not to the current directory, so the documented command
// works from the repository root, from wiki/, and from a git hook alike. Resolving
// from cwd meant `cd wiki && node ../tools/build-wiki.mjs` crashed inside readdir
// with nothing to say about why.
const ROOT = path.resolve(path.dirname(url.fileURLToPath(import.meta.url)), '..');
const SKILLS_DIR = path.join(ROOT, 'data', 'skills');
const OUT_DIR = path.join(ROOT, 'wiki', 'content', 'skills');

if (!fs.existsSync(SKILLS_DIR)) {
  console.error('No skill data at ' + SKILLS_DIR);
  console.error('This script expects to sit in tools/ beside data/ and wiki/.');
  process.exit(2);
}

// Reading order only. A skill missing from this list still gets a page; see
// discoverSkills. Never treat it as the set of skills that exist.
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

/** A figure for a table cell. Keeps one decimal where the data has one, and says
 *  plainly when something is worth nothing rather than printing a bare zero. */
function fig(n) {
  if (n === 0) return 'Nothing';
  if (!Number.isInteger(n)) return (Math.round(n * 10) / 10).toLocaleString('en-US');
  return num(n);
}

/**
 * Names for the action keys in xp.action_values. The keys are written for the mod;
 * these are the same things said the way a player would say them. A key with no
 * entry falls back to its own words, so new actions still render.
 */
const ACTIONS = {
  // fishing
  fish_caught: 'Catching a fish',
  treasure_caught: 'Pulling up treasure',
  junk_caught: 'Pulling up junk',
  // acrobatics
  fall_damage_taken_per_hp: 'Each point of fall damage you take',
  roll_success_per_hp: 'Each point of damage a roll absorbs',
  dodge_success_per_hp: 'Each point of damage you dodge',
  // alchemy
  brew_base_potion: 'Brewing a base potion',
  brew_effect_potion: 'Brewing a potion that does something',
  brew_extended: 'Making a potion last longer',
  brew_amplified: 'Making a potion stronger',
  brew_splash_or_lingering: 'Making it a splash or lingering potion',
  brew_non_vanilla: 'Brewing something the base game has no recipe for',
  // smithing
  netherite_upgrade: 'Upgrading a tool or armour piece to netherite',
  apply_armour_trim: 'Applying an armour trim',
  combine_enchanted_items: 'Combining two enchanted items',
  apply_enchanted_book: 'Applying an enchanted book',
  anvil_repair_per_durability_point: 'Each point of durability an anvil restores',
  smelt_one_item: 'Smelting one item',
  craft_anything: 'Crafting anything',
};
function prettyAction(key) {
  if (ACTIONS[key]) return ACTIONS[key];
  const words = key.replace(/_/g, ' ');
  return words.charAt(0).toUpperCase() + words.slice(1);
}

/** Same name, lowercased, for use inside a sentence. */
function inSentence(text) {
  return text.charAt(0).toLowerCase() + text.slice(1);
}

/** The "Holds its value" cell. A row worth nothing has no value to hold. */
function holdsCell(value, fade) {
  if (value === 0) return '\u2014';
  return fade ? 'Halves by level ' + num(fade.half_value_at_level) : 'Always';
}

/** Short subjects for the pacing notice, where the full action name reads badly. */
const LIMIT_SUBJECT = {
  dodge_success_per_hp: 'Dodging',
  roll_success_per_hp: 'Rolling',
  fall_damage_taken_per_hp: 'Falling',
};

/** A condition rather than a thing you hit, so it is explained under the table. */
const CONDITIONS = {
  spawner_spawned: 'Anything that came out of a spawner',
};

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

  // A decimal point is not a full stop. Guard "3.14" before splitting, or a note
  // containing a figure loses the words between the previous full stop and the
  // decimal: "Fortune V averages 3.14 drops" became "20, which is 43 per cent more".
  const GUARD = '\u0000';
  const guarded = notes.replace(/(\d)\.(\d)/g, '$1' + GUARD + '$2');

  // Split, never match. A match drops anything it fails to match, including a
  // final sentence with no closing punctuation; a split cannot lose text.
  const sentences = guarded.split(/(?<=[.!?])(?=\s|$)/);
  const kept = sentences.filter(s => !RATIONALE.some(m => s.toLowerCase().includes(m)));
  return (kept.length ? kept : sentences.slice(0, 1))
    .join('')
    .split(GUARD).join('.')
    .trim();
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

/** Skills paid per action rather than per block: fishing, alchemy, acrobatics, smithing. */
function actionTable(xp) {
  const rows = Object.entries(xp.action_values || {})
    .filter(([k]) => !k.startsWith('_'))
    .sort((a, b) => b[1] - a[1]);
  if (!rows.length) return '';

  const fading = xp.fading_sources || {};
  let out = '| What you do | XP each | Holds its value |\n|---|---:|---|\n';
  for (const [id, value] of rows) {
    const fade = fading[id];
    out += `| ${prettyAction(id)} | ${fig(value)} | ${holdsCell(value, fade)} |\n`;
  }
  return out;
}

/** Skills paid per point of damage dealt: swords, axes, archery, maces. */
function damageTable(xp) {
  const per = xp.per_damage_point;
  const rows = Object.entries(xp.target_multipliers || {})
    .filter(([k]) => !k.startsWith('_'))
    .sort((a, b) => b[1] - a[1]);
  if (!per || !rows.length) return '';

  const fading = xp.fading_sources || {};
  let out = `You are paid for damage dealt, not for kills. A plain hit is worth **${fig(per)} XP a point**, `;
  out += 'and what you are fighting multiplies it. Take ten points off something and you earn ten times ';
  out += 'the figure below, whether or not it dies.\n\n';
  out += '| What you hit | XP per point of damage | Holds its value |\n|---|---:|---|\n';
  for (const [id, mult] of rows) {
    const fade = fading[id];
    out += `| ${prettyBlock(id)} | ${fig(per * mult)} | ${holdsCell(per * mult, fade)} |\n`;
  }
  return out;
}

/** Conditions in fading_sources that are not rows in the table above it. */
function conditionNotes(xp) {
  const fading = xp.fading_sources || {};
  let out = '';
  for (const [id, fade] of Object.entries(fading)) {
    if (id.startsWith('_') || !CONDITIONS[id]) continue;
    out += `${CONDITIONS[id]} is worth half by level ${num(fade.half_value_at_level)}, whatever it is, so a mob farm stops carrying the skill early.\n\n`;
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
  out += `| A typical hour earns | ${num(xp.estimated_xp_per_hour)} XP, about ${(xp.estimated_xp_per_hour / levelCost(xp, 1)).toFixed(1).replace(/\.0$/, '')} levels |\n`;
  out += `| One level is worth | about ${Math.round(minutesPerLevel(xp, 1))} minutes of play |\n`;
  // Computed, not the intended_hours_to_knee figure: that is the design target, and a skill
  // whose cost has been retuned no longer matches it. Herbalism is the first such skill.
  out += `| Level 1000 takes | about ${num(Math.round(1000 * levelCost(xp, 1) / xp.estimated_xp_per_hour))} hours |\n`;
  out += `| Perks | ${(s.perks || []).length}${s.active_ability ? ', plus one active ability' : ''} |\n\n`;

  // A skill is paid one of three ways: per block broken, per point of damage dealt,
  // or per action performed. Each gets the same section, built from whichever the data has.
  const live = o => Object.entries(o || {}).filter(([k]) => !k.startsWith('_')).sort((a, b) => b[1] - a[1]);
  const sourceRows = live(xp.sources);
  const targetRows = live(xp.target_multipliers);
  const actionRows = live(xp.action_values);

  let best = [];
  let table = '';
  if (sourceRows.length) {
    best = sourceRows.slice(0, 3).map(([k, v]) => `**${prettyBlock(k)}** at ${num(v)} XP`);
    table = xpTable(xp);
  } else if (targetRows.length && xp.per_damage_point) {
    // Several targets often share the top multiplier; naming them once reads better.
    const byValue = new Map();
    for (const [k, m] of targetRows) {
      const v = fig(xp.per_damage_point * m);
      if (!byValue.has(v)) byValue.set(v, []);
      byValue.get(v).push(prettyBlock(k));
    }
    best = [...byValue.entries()].slice(0, 3)
      .map(([v, names]) => `**${names.slice(0, 3).join(', ')}** at ${v} XP a point`);
    table = damageTable(xp);
  } else if (actionRows.length) {
    best = actionRows.filter(([, v]) => v > 0).slice(0, 3)
      .map(([k, v]) => `**${inSentence(prettyAction(k))}** at ${fig(v)} XP`);
    table = actionTable(xp);
  }

  if (table) {
    if (best.length) out += `> [!tip] Fastest XP\n> ${best.join(', ')}.\n\n`;
    out += '## What earns XP\n\n' + table + '\n';

    const fadingRows = Object.keys(xp.fading_sources || {})
      .filter(k => !k.startsWith('_') && !CONDITIONS[k]);
    if (fadingRows.length) {
      out += 'A fading source is worth half at the level shown, a third at twice that level, and a little for ever after, so the cheap ones stop carrying the skill as you climb.\n\n';
    }
    out += conditionNotes(xp);

    const denied = Object.entries(xp.denied_sources || {}).filter(([k]) => !k.startsWith('_'));
    if (denied.length) {
      out += '### What earns nothing\n\n';
      for (const [, why] of denied) out += `- ${stripRationale(why)}\n`;
      out += '\n';
    }

    const limits = Object.entries(xp.payout_limits || {}).filter(([k]) => !k.startsWith('_'));
    if (limits.length) {
      out += '> [!warning] Paced on purpose\n';
      for (const [k, l] of limits) {
        const bits = [];
        if (l.cooldown_ticks) {
          const secs = l.cooldown_ticks / 20;
          bits.push(secs === 1 ? 'at most once a second' : `at most once every ${secs} seconds`);
        }
        if (l.max_per_minute) bits.push(`at most ${num(l.max_per_minute)} times a minute`);
        out += `> ${LIMIT_SUBJECT[k] || prettyAction(k)} pays ${bits.join(', and ')}.\n`;
      }
      out += '\n';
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

/* ------------------------------------------------------------- the skill list */

/** Every skill the mod actually ships, taken from the data folder rather than from a
 *  list kept here by hand. A file whose name starts with _ is shared data and not a
 *  skill (_treasure.json). ORDER decides what comes first; anything it does not
 *  mention still gets a page, appended in name order. That matters: a skill that
 *  exists with no page is the one fault a regenerate-and-compare check cannot see,
 *  because the output does not change. */
function discoverSkills() {
  const ids = fs.readdirSync(SKILLS_DIR)
    .filter(f => f.endsWith('.json') && !f.startsWith('_'))
    .map(f => f.slice(0, -'.json'.length));
  const first = ORDER.filter(id => ids.includes(id));
  const rest = ids.filter(id => !ORDER.includes(id)).sort();
  return [...first, ...rest];
}

function renderPage(id) {
  const file = path.join(SKILLS_DIR, id + '.json');
  return buildPage(JSON.parse(fs.readFileSync(file, 'utf8')));
}

/* ------------------------------------------------------------------- the diff */

/** Line endings are never a real fault, so they are never reported as one. */
const normalise = t => t.replace(/\r\n/g, '\n');

/** A unified diff of two texts, changed parts only, with a little context.
 *  The check prints this instead of only saying a page is stale, because a figure
 *  that moved can only be judged by reading what it moved from. */
function unifiedDiff(before, after, label) {
  const a = normalise(before).split('\n');
  const b = normalise(after).split('\n');
  const m = a.length, n = b.length;

  // Longest common subsequence. These pages are a few hundred lines; this is cheap.
  const lcs = Array.from({ length: m + 1 }, () => new Uint32Array(n + 1));
  for (let i = m - 1; i >= 0; i--) {
    for (let j = n - 1; j >= 0; j--) {
      lcs[i][j] = a[i] === b[j]
        ? lcs[i + 1][j + 1] + 1
        : Math.max(lcs[i + 1][j], lcs[i][j + 1]);
    }
  }

  const ops = [];
  let i = 0, j = 0;
  while (i < m && j < n) {
    if (a[i] === b[j]) ops.push([' ', a[i++], j++]);
    else if (lcs[i + 1][j] >= lcs[i][j + 1]) ops.push(['-', a[i++]]);
    else ops.push(['+', b[j++]]);
  }
  while (i < m) ops.push(['-', a[i++]]);
  while (j < n) ops.push(['+', b[j++]]);

  const near = new Set();
  ops.forEach((op, k) => {
    if (op[0] !== ' ') for (let d = -2; d <= 2; d++) near.add(k + d);
  });

  const out = ['--- ' + label + '  (committed)', '+++ ' + label + '  (what the data says)'];
  let skipped = false;
  ops.forEach((op, k) => {
    if (near.has(k)) { out.push(op[0] + ' ' + op[1]); skipped = false; }
    else if (!skipped) { out.push('@@'); skipped = true; }
  });
  return out.join('\n');
}

/* ------------------------------------------------------------- the front page */

const COUNT_WORDS = ['no', 'one', 'two', 'three', 'four', 'five', 'six', 'seven',
                     'eight', 'nine', 'ten', 'eleven', 'twelve', 'thirteen',
                     'fourteen', 'fifteen', 'sixteen', 'seventeen', 'eighteen',
                     'nineteen', 'twenty'];

/** index.md is hand-written prose on purpose. But two things in it are facts that
 *  rot: how many skills there are, and their names. Guard only those, so the prose
 *  stays a person's to write and the facts stay unable to lie. */
function indexFaults(ids) {
  const file = path.join(ROOT, 'wiki', 'content', 'index.md');
  const shown = path.relative(ROOT, file);
  if (!fs.existsSync(file)) return [shown + ' is missing'];

  const text = fs.readFileSync(file, 'utf8');
  const faults = [];

  const linked = new Set([...text.matchAll(/\[\[skills\/([a-z0-9_]+)(?:\||\]\])/g)].map(m => m[1]));
  const absent = ids.filter(id => !linked.has(id));
  const ghosts = [...linked].filter(id => !ids.includes(id));
  if (absent.length) faults.push(shown + ' never links: ' + absent.join(', '));
  if (ghosts.length) faults.push(shown + ' links skills with no data file: ' + ghosts.join(', '));

  const word = COUNT_WORDS[ids.length];
  if (word && !new RegExp('\\b' + word + ' skills\\b', 'i').test(text)) {
    faults.push(shown + ' should say "' + word + ' skills"; there are ' + ids.length);
  }
  return faults;
}

/* ------------------------------------------------------------------ main */

const args = process.argv.slice(2);
const checking = args.includes('--check');
const picked = args.filter(a => !a.startsWith('-'));

const everySkill = discoverSkills();
const wanted = picked.length ? picked : everySkill;

for (const id of wanted) {
  if (!fs.existsSync(path.join(SKILLS_DIR, id + '.json'))) {
    console.error('No such skill: ' + id);
    process.exit(2);
  }
}

if (!checking) {
  fs.mkdirSync(OUT_DIR, { recursive: true });
  for (const id of wanted) {
    const file = path.join(OUT_DIR, id + '.md');
    fs.writeFileSync(file, renderPage(id));
    console.log('wrote ' + path.relative(ROOT, file));
  }
  process.exit(0);
}

const faults = [];
for (const id of wanted) {
  const file = path.join(OUT_DIR, id + '.md');
  const shown = path.relative(ROOT, file);
  const fresh = renderPage(id);

  if (!fs.existsSync(file)) {
    faults.push(id + ' has a data file but no page at ' + shown);
    continue;
  }
  const onDisk = fs.readFileSync(file, 'utf8');
  if (normalise(onDisk) !== normalise(fresh)) {
    faults.push(shown + ' is not what the data produces');
    console.error(unifiedDiff(onDisk, fresh, shown));
    console.error('');
  }
}

// Only meaningful over the whole set, so skip it when one skill was named.
if (!picked.length) faults.push(...indexFaults(everySkill));

if (faults.length) {
  console.error('The wiki does not match the mod data:');
  for (const f of faults) console.error('  - ' + f);
  console.error('');
  console.error('Run  node tools/build-wiki.mjs  and commit the pages with the change');
  console.error('that caused them. Never hand-edit a page: the next run overwrites it.');
  process.exit(1);
}

console.log(wanted.length + ' pages match the data, and the front page agrees.');
