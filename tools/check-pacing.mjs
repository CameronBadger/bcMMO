/* Sweeps every skill file and reports pacing problems.
   Run from the project root:  node tools/check-pacing.mjs            */
import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';

const DIR = 'data/skills';
const HOURS = [10, 50, 100, 250, 500, 1000];
const KNEE = 1000;

// A leading underscore marks a file in this folder that is not a skill: the shared treasure
// table lives here so the build copies it in with the rest, and it has no perks to check.
const skills = readdirSync(DIR).filter(f => f.endsWith('.json') && !f.startsWith('_'))
  .map(f => JSON.parse(readFileSync(join(DIR, f), 'utf8')));

const levelAt = (sk, h) => Math.max(1, h * sk.xp.estimated_xp_per_hour / sk.xp.base);
const hoursFor = (sk, lvl) => lvl * sk.xp.base / sk.xp.estimated_xp_per_hour;

function valueAt(p, L){
  if (p.unlocked_at && L < p.unlocked_at) return 0;
  let v;
  if (p.ranks) { v = 0; for (const r of p.ranks) if (L >= r.level) v = r.value; }
  else if (p.asymptotic) v = 100 * L / (L + p.asymptotic.half_point);
  else if (p.curve) {
    const c = p.curve, k = c.knee.level, full = c.knee.value;
    v = L <= k ? full * L / k : full + (c.tail_per_1000_levels || 0) * (L - k) / 1000;
    if (c.floor != null) v = Math.max(v, c.floor);
  } else return null;
  if (p.hard_stop) v = Math.min(v, p.hard_stop.value);
  return v;
}

const findings = [];
const flag = (sev, skill, what, msg) => findings.push({sev, skill, what, msg});

console.log('\n=== PACE ===');
console.log('skill'.padEnd(13) + HOURS.map(h => String(h+'h').padStart(8)).join('') + '   knee at');
for (const sk of skills){
  const row = HOURS.map(h => String(Math.round(levelAt(sk, h))).padStart(8)).join('');
  const kneeH = Math.round(hoursFor(sk, KNEE));
  console.log(sk.display_name.padEnd(13) + row + '   ' + kneeH + ' h');
  if (kneeH > 800) flag('WARN', sk.skill, 'pace', `level 1000 takes ${kneeH} hours, the slowest in the set`);
  if (kneeH < 200) flag('WARN', sk.skill, 'pace', `level 1000 takes only ${kneeH} hours, far faster than the rest`);
}

console.log('\n=== PERKS AT 250 HOURS (a committed player, one season) ===');
for (const sk of skills){
  const L = levelAt(sk, 250);
  for (const p of (sk.perks || [])){
    const v = valueAt(p, L);
    if (v == null) continue;
    const full = p.ranks ? p.ranks[p.ranks.length-1].value
               : p.asymptotic ? 100
               : p.curve ? p.curve.knee.value
               : null;
    if (full == null){
      // A switch rather than a curve: it is either on or it is not, and a share means nothing.
      const on = L >= (p.unlocked_at || 0);
      console.log(`  ${(sk.display_name+' \u00b7 '+p.name).padEnd(34)} ${(on?'on':'locked').padStart(7)}  (a switch, with no number behind it)`);
      continue;
    }
    const share = full ? v / full : 0;
    console.log(`  ${(sk.display_name+' · '+p.name).padEnd(34)} ${v.toFixed(1).padStart(7)}  (${Math.round(share*100)}% of its level-1000 value)`);
    // A perk that unlocks at 1000 is the top of its tree and is meant to be out of reach for
    // a season; saying so every run would train everyone to ignore the warnings.
    if (share < 0.15 && (p.unlocked_at || 0) < 1000) flag('WARN', sk.skill, p.id, `only ${Math.round(share*100)}% of its full value after 250 hours — effectively dead content for a season`);
  }
}

console.log('\n=== MILESTONES, IN HOURS ===');
for (const sk of skills){
  const all = [...(sk.milestones || [])];
  if (sk.active_ability) all.push({level: sk.active_ability.unlocked_at, name: sk.active_ability.name + ' (ability)'});
  for (const p of (sk.perks || [])) if (p.unlocked_at) all.push({level: p.unlocked_at, name: p.name});
  all.sort((a,b) => a.level - b.level);
  if (!all.length){ flag('WARN', sk.skill, 'milestones', 'no unlocks at all, so the early game is pure percentages'); continue; }
  const line = all.map(m => `${m.name} ${Math.round(hoursFor(sk, m.level))}h`).join(' · ');
  console.log(`  ${sk.display_name.padEnd(13)} ${line}`);
  const first = Math.round(hoursFor(sk, all[0].level));
  if (first > 60) flag('WARN', sk.skill, 'first unlock', `nothing unlocks for the first ${first} hours`);
  for (const m of all)
    if (hoursFor(sk, m.level) > 700) flag('WARN', sk.skill, m.name, `unlocks at ${Math.round(hoursFor(sk, m.level))} hours, which almost nobody will reach`);
}

console.log('\n=== HARD STOPS ===');
for (const sk of skills) for (const p of (sk.perks || [])){
  if (!p.hard_stop) continue;
  let hitLevel = null;
  for (let L = 1; L <= 100000; L += 10){
    let raw;
    if (p.ranks){ raw = 0; for (const r of p.ranks) if (L >= r.level) raw = r.value; }
    else if (p.asymptotic) raw = 100 * L / (L + p.asymptotic.half_point);
    else { const c = p.curve, k = c.knee.level, full = c.knee.value;
           raw = L <= k ? full * L / k : full + (c.tail_per_1000_levels || 0) * (L - k) / 1000; }
    if (raw >= p.hard_stop.value){ hitLevel = L; break; }
  }
  const h = hitLevel ? Math.round(hoursFor(sk, hitLevel)) : null;
  console.log(`  ${(sk.display_name+' · '+p.name).padEnd(34)} stop ${String(p.hard_stop.value).padStart(5)}  ${hitLevel ? 'reached at level '+hitLevel+' ('+h+' h)' : 'never reached'}`);
  if (hitLevel && h < 400) flag('WARN', sk.skill, p.id, `hits its hard stop after only ${h} hours, so every level past that gives nothing`);
  if (!hitLevel) flag('INFO', sk.skill, p.id, 'hard stop is unreachable, so it is documentation rather than a limit');
}

console.log('\n=== FINDINGS ===');
if (!findings.length) console.log('  none');
for (const f of findings.sort((a,b) => a.sev.localeCompare(b.sev)))
  console.log(`  [${f.sev}] ${f.skill} · ${f.what}: ${f.msg}`);
console.log(`\n  ${findings.filter(f=>f.sev==='WARN').length} warnings, ${findings.filter(f=>f.sev==='INFO').length} notes\n`);
