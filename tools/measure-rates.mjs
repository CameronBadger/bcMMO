// Turn recorded Minecraft statistics into real experience-per-hour figures,
// using the same experience tables the mod will use.
//
//   node tools/measure-rates.mjs
//
// Reads  data/measured/raw/<world>/<uuid>.json   (vanilla statistics files)
//        data/skills/*.json                      (the experience tables)
// Writes data/measured/observed.json             (per player, per skill)

import fs from 'node:fs';
import path from 'node:path';

// Run this from the project root.
const ROOT = process.cwd();
const RAW = path.join(ROOT, 'data', 'measured', 'raw');
const SKILLS = path.join(ROOT, 'data', 'skills');

const TICKS_PER_HOUR = 72000;
const MIN_HOURS = 1;

const names = JSON.parse(fs.readFileSync(path.join(ROOT, 'data', 'measured', 'players.json'), 'utf8'));
const skills = {};
for (const f of fs.readdirSync(SKILLS).filter(f => f.endsWith('.json'))) {
  const s = JSON.parse(fs.readFileSync(path.join(SKILLS, f), 'utf8'));
  skills[s.skill] = s;
}

// Which skill owns which recorded block. A block the tables do not mention earns nothing,
// exactly as it would in game.
const BLOCK_SKILLS = ['mining', 'woodcutting', 'excavation', 'herbalism'];

// Minecraft stores damage as tenths of a damage point.
const DAMAGE_SCALE = 10;

function blockXp(skill, mined) {
  const src = skills[skill].xp.sources || {};
  let xp = 0, counted = 0;
  for (const [block, n] of Object.entries(mined)) {
    if (src[block] != null) { xp += src[block] * n; counted += n; }
  }
  return { xp, counted };
}

// Average target multiplier, weighted by what the player actually killed.
function averageMultiplier(skill, killed) {
  const mult = skills[skill].xp.target_multipliers || {};
  let total = 0, weight = 0;
  for (const [mob, n] of Object.entries(killed)) {
    total += (mult[mob] != null ? mult[mob] : 1) * n;
    weight += n;
  }
  return weight ? total / weight : 1;
}

// Split melee and ranged damage by how often each weapon was swung or fired.
function weaponSplit(used) {
  const sum = re => Object.entries(used)
    .filter(([k]) => re.test(k))
    .reduce((a, [, v]) => a + v, 0);
  const sword = sum(/_sword$/);
  const axe = sum(/_axe$/);          // also counts chopping, so this is an upper bound
  const bow = sum(/:bow$|crossbow$/);
  const mace = sum(/:mace$/);
  const total = sword + axe + bow + mace;
  if (!total) return { swords: 0, axes: 0, archery: 0, maces: 0 };
  return { swords: sword / total, axes: axe / total, archery: bow / total, maces: mace / total };
}

const out = { generated: new Date().toISOString().slice(0, 10), worlds: {} };

for (const world of fs.readdirSync(RAW).filter(d => fs.statSync(path.join(RAW, d)).isDirectory())) {
  const players = [];
  for (const file of fs.readdirSync(path.join(RAW, world)).filter(f => f.endsWith('.json'))) {
    const data = JSON.parse(fs.readFileSync(path.join(RAW, world, file), 'utf8')).stats || {};
    const custom = data['minecraft:custom'] || {};
    const hours = (custom['minecraft:play_time'] || 0) / TICKS_PER_HOUR;
    if (hours < MIN_HOURS) continue;

    const mined = data['minecraft:mined'] || {};
    const killed = data['minecraft:killed'] || {};
    const used = data['minecraft:used'] || {};

    const perSkill = {};
    const evidence = {};

    for (const skill of BLOCK_SKILLS) {
      const { xp, counted } = blockXp(skill, mined);
      perSkill[skill] = xp / hours;
      evidence[skill] = { blocks: counted };
    }

    // Combat. Recorded damage is the only honest basis: most kills on this server
    // came from farms, where the player dealt no damage at all.
    const damagePoints = (custom['minecraft:damage_dealt'] || 0) / DAMAGE_SCALE;
    const split = weaponSplit(used);
    for (const skill of ['swords', 'axes', 'archery', 'maces']) {
      const perPoint = skills[skill].xp.per_damage_point || 0;
      const mult = averageMultiplier(skill, killed);
      perSkill[skill] = damagePoints * split[skill] * perPoint * mult / hours;
      evidence[skill] = { share_of_weapon_use: +split[skill].toFixed(3), avg_multiplier: +mult.toFixed(2) };
    }
    evidence.damage_points = Math.round(damagePoints);
    evidence.mob_kills_recorded = custom['minecraft:mob_kills'] || 0;
    evidence.kills_by_hand = Object.values(killed).reduce((a, b) => a + b, 0);

    // Fishing.
    const caught = custom['minecraft:fish_caught'] || 0;
    perSkill.fishing = caught * (skills.fishing.xp.action_values.fish_caught || 0) / hours;
    evidence.fishing = { fish_caught: caught };

    // Alchemy and Smithing, from how often the player used the station.
    const brews = custom['minecraft:interact_with_brewingstand'] || 0;
    perSkill.alchemy = brews * (skills.alchemy.xp.action_values.brew_effect_potion || 0) / hours;
    evidence.alchemy = { brewing_stand_uses: brews, note: 'An interaction is not a finished brew, so this is an upper bound.' };

    const anvil = custom['minecraft:interact_with_anvil'] || 0;
    const smith = custom['minecraft:interact_with_smithing_table'] || 0;
    perSkill.smithing = (anvil * (skills.smithing.xp.action_values.apply_enchanted_book || 0)
                       + smith * (skills.smithing.xp.action_values.netherite_upgrade || 0)) / hours;
    evidence.smithing = { anvil_uses: anvil, smithing_table_uses: smith };

    // Acrobatics, from damage taken by falling.
    const fall = (custom['minecraft:fall_one_cm'] || 0);
    perSkill.acrobatics = 0;
    evidence.acrobatics = { note: 'Not recorded by the game in a usable form; left unmeasured.', fall_cm: fall };

    players.push({
      player: names[file.replace('.json', '')] || file.replace('.json', '').slice(0, 8),
      hours: +hours.toFixed(1),
      xp_per_hour: Object.fromEntries(Object.entries(perSkill).map(([k, v]) => [k, Math.round(v)])),
      evidence
    });
  }
  players.sort((a, b) => b.hours - a.hours);
  out.worlds[world] = players;
}

fs.writeFileSync(path.join(ROOT, 'data', 'measured', 'observed.json'), JSON.stringify(out, null, 2));

// ---- report ----------------------------------------------------------------
const pad = (s, n) => String(s).padEnd(n);
const num = (s, n) => String(s).padStart(n);

console.log('\nMEASURED EXPERIENCE PER HOUR vs ASSUMED\n');
const order = ['mining', 'woodcutting', 'excavation', 'herbalism', 'swords', 'axes', 'archery', 'maces', 'fishing', 'alchemy', 'smithing'];

for (const [world, players] of Object.entries(out.worlds)) {
  console.log('World: ' + world);
  for (const p of players.slice(0, 3)) {
    console.log('  ' + p.player + '  (' + p.hours + ' h)');
    console.log('    ' + pad('skill', 13) + num('assumed', 10) + num('measured', 10) + num('ratio', 8) + num('real h to 1000', 16));
    for (const s of order) {
      const assumed = skills[s].xp.estimated_xp_per_hour;
      const measured = p.xp_per_hour[s] || 0;
      const ratio = measured / assumed;
      const realHours = measured > 0 ? (skills[s].xp.base * 1000) / measured : Infinity;
      console.log('    ' + pad(s, 13) + num(assumed, 10) + num(measured, 10)
        + num(ratio ? ratio.toFixed(2) + 'x' : '-', 8)
        + num(isFinite(realHours) ? Math.round(realHours) + ' h' : 'never', 16));
    }
    console.log('');
  }
}

// The question the rates exist to answer: where would each recorded player actually be?
console.log('LEVEL EACH RECORDED PLAYER WOULD HAVE REACHED\n');
console.log('  ' + pad('player', 26) + num('hours', 8) + order.map(s => num(s.slice(0, 4), 7)).join(''));
for (const [world, players] of Object.entries(out.worlds)) {
  for (const p of players) {
    if (p.hours < 50) continue;
    const cells = order.map(s => {
      const lvl = (p.xp_per_hour[s] || 0) * p.hours / skills[s].xp.base;
      return num(lvl < 1 ? '-' : Math.round(lvl), 7);
    }).join('');
    console.log('  ' + pad(p.player + ' \u00b7 ' + world, 26) + num(Math.round(p.hours), 8) + cells);
  }
}
console.log('\n  Columns: ' + order.join(', '));
console.log('  Level 1000 is the knee. Past it every perk keeps growing, slowly, forever.\n');

console.log('Written: data/measured/observed.json');
