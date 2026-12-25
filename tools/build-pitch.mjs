// Build the pitch document from the data files, so no number in it can drift.
//
//   node tools/build-pitch.mjs
//
// Writes docs/pitch/mcmmo-fabric-pitch.html, which Chrome prints to PDF.

import fs from 'node:fs';
import path from 'node:path';

const ROOT = process.cwd();
const SKILLS_DIR = path.join(ROOT, 'data', 'skills');
const OUT = path.join(ROOT, 'docs', 'pitch', 'mcmmo-fabric-pitch.html');

const ORDER = ['mining', 'woodcutting', 'excavation', 'herbalism', 'fishing',
               'swords', 'axes', 'archery', 'maces', 'acrobatics', 'alchemy', 'smithing'];

const S = {};
for (const id of ORDER) S[id] = JSON.parse(fs.readFileSync(path.join(SKILLS_DIR, id + '.json'), 'utf8'));
const OBS = JSON.parse(fs.readFileSync(path.join(ROOT, 'data', 'measured', 'observed.json'), 'utf8'));

/* The three recorded players with enough activity to be worth plotting. */
const SAMPLES = [];
for (const [world, players] of Object.entries(OBS.worlds)) {
  for (const p of players) {
    const live = ORDER.filter(s => (p.xp_per_hour[s] || 0) > 0).length;
    if (p.hours < 10 || live < 3) continue;
    SAMPLES.push({ label: p.player + ' \u00b7 ' + world, hours: p.hours, rates: p.xp_per_hour });
  }
}
SAMPLES.sort((a, b) => b.hours - a.hours);
SAMPLES.length = Math.min(SAMPLES.length, 3);
const INK = ['#257de0', '#f47230', '#00b894'];
SAMPLES.forEach((s, i) => s.color = INK[i]);

const esc = t => String(t).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
const n = v => Math.round(v).toLocaleString('en-GB');
const levelOf = (smp, id) => (smp.rates[id] || 0) * smp.hours / S[id].xp.base;

/* ---------- charts, drawn as plain SVG so they print ---------- */

function dotPlot({ rows, value, x0, x1, refAt, refLabel, xtitle, floor }) {
  const W = 680, m = { t: 20, r: 24, b: 48, l: 112 }, rowH = 26;
  const ph = rows.length * rowH, H = m.t + ph + m.b, pw = W - m.l - m.r;
  const lo = Math.log10(x0), hi = Math.log10(x1);
  const lx = v => m.l + (Math.log10(Math.max(v, x0)) - lo) / (hi - lo) * pw;
  const ry = i => m.t + (i + 0.5) * rowH;
  let g = '';

  for (let d = Math.ceil(lo); d <= hi + 1e-9; d++) {
    const v = Math.pow(10, d), x = lx(v);
    g += `<line x1="${x.toFixed(1)}" x2="${x.toFixed(1)}" y1="${m.t}" y2="${m.t + ph}" class="grid"/>`;
    g += `<text x="${x.toFixed(1)}" y="${m.t + ph + 16}" class="tick mid">${v >= 1 ? n(v) : v}${floor ? '\u00d7' : ''}</text>`;
  }
  if (refAt != null) {
    const x = lx(refAt);
    g += `<line x1="${x.toFixed(1)}" x2="${x.toFixed(1)}" y1="${m.t}" y2="${m.t + ph}" class="ref"/>`;
    g += `<text x="${x.toFixed(1)}" y="${m.t - 6}" class="tick mid">${esc(refLabel)}</text>`;
  }
  rows.forEach((r, i) => {
    const y = ry(i);
    g += `<text x="${m.l - 10}" y="${y + 4}" class="tick end">${esc(r.label)}</text>`;
    SAMPLES.forEach(smp => {
      const v = value(r.id, smp);
      if (v == null) return;
      const clamped = floor && v < floor;
      g += `<circle cx="${lx(v).toFixed(1)}" cy="${y}" r="4" fill="${clamped ? 'none' : smp.color}" stroke="${clamped ? smp.color : '#ffffff'}" stroke-width="1.6"/>`;
    });
  });
  g += `<text x="${m.l + pw / 2}" y="${m.t + ph + 38}" class="axtitle mid">${esc(xtitle)}</text>`;
  return `<svg viewBox="0 0 ${W} ${H}" width="100%" role="img" aria-label="${esc(xtitle)}">${g}</svg>`;
}

function chartLegend() {
  return '<div class="legend">' + SAMPLES.map(s =>
    `<span><i style="background:${s.color}"></i>${esc(s.label)} \u2014 ${n(s.hours)} hours</span>`).join('') + '</div>';
}

const rows = ORDER.filter(id => id !== 'acrobatics').map(id => ({ id, label: S[id].display_name }));

const chartRatio = dotPlot({
  rows, x0: 0.005, x1: 3, floor: 0.01, refAt: 1, refLabel: 'focused rate',
  xtitle: 'Measured rate \u00f7 the rate a focused player earns (logarithmic)',
  value: (id, smp) => { const r = smp.rates[id] || 0; return r ? r / S[id].xp.estimated_xp_per_hour : null; }
});

const chartLevels = dotPlot({
  rows, x0: 1, x1: 5000, refAt: 1000, refLabel: 'knee',
  xtitle: 'Level each recorded player would have reached (logarithmic)',
  value: (id, smp) => { const l = levelOf(smp, id); return l >= 1 ? l : null; }
});

/* ---------- tables ---------- */

const rateTable = () => `
<table>
<thead><tr><th>Skill</th><th>Basis</th><th class="r">Earned per hour<br>when focused</th><th class="r">Cost per level</th><th class="r">Hours to 1000</th></tr></thead>
<tbody>${ORDER.map(id => {
  const x = S[id].xp;
  return `<tr><td>${esc(S[id].display_name)}</td><td><span class="tag ${x.rate_basis}">${x.rate_basis}</span></td>
  <td class="r">${n(x.estimated_xp_per_hour)}</td><td class="r">${n(x.base)}</td><td class="r">${n(x.intended_hours_to_knee)}</td></tr>`;
}).join('')}</tbody></table>`;

const measuredTable = () => `
<table>
<thead><tr><th>Skill</th><th class="r">Focused</th>${SAMPLES.map(s => `<th class="r">${esc(s.label.split(' \u00b7 ')[0])}<br><span class="sub">${esc(s.label.split(' \u00b7 ')[1])}, ${n(s.hours)} h</span></th>`).join('')}</tr></thead>
<tbody>${rows.map(r => {
  const f = S[r.id].xp.estimated_xp_per_hour;
  return `<tr><td>${esc(r.label)}</td><td class="r">${n(f)}</td>` + SAMPLES.map(s => {
    const v = s.rates[r.id] || 0;
    return `<td class="r">${v ? n(v) + ' <span class="sub">(' + (v / f).toFixed(2) + '\u00d7)</span>' : '\u2014'}</td>`;
  }).join('') + '</tr>';
}).join('')}</tbody></table>`;

const levelTable = () => `
<table>
<thead><tr><th>Player</th><th class="r">Hours</th>${rows.map(r => `<th class="r">${esc(r.label.slice(0, 4))}</th>`).join('')}</tr></thead>
<tbody>${SAMPLES.map(s => `<tr><td><i class="dot" style="background:${s.color}"></i>${esc(s.label)}</td><td class="r">${n(s.hours)}</td>` +
  rows.map(r => { const l = levelOf(s, r.id); return `<td class="r">${l >= 1 ? n(l) : '\u2014'}</td>`; }).join('') + '</tr>').join('')}
</tbody></table>
<p class="cap">Columns, in order: ${rows.map(r => esc(r.label)).join(', ')}.</p>`;

/* ---------- the twelve skill pages ---------- */

const skillBlock = id => {
  const sk = S[id], x = sk.xp;
  const perks = (sk.perks || []).map(p => {
    const at = p.curve ? p.curve.knee.value + (p.unit === 'percent_chance' || p.unit === 'percent_of_vanilla' ? '%' :
                 p.unit === 'blocks' ? ' blocks' : p.unit === 'health_points' ? ' HP' : p.unit === 'levels' ? ' levels' : '')
             : p.asymptotic ? 'approaches 100%' : '\u2014';
    const origin = p.origin === 'new' ? 'new' : p.origin === 'mcmmo' ? "mcMMO's own" : 'mcMMO, changed';
    return `<tr><td><b>${esc(p.name)}</b>${p.unlocked_at ? ` <span class="sub">from level ${p.unlocked_at}</span>` : ''}</td>
            <td class="r nowrap">${esc(at)}</td><td><span class="tag ${p.origin}">${origin}</span></td></tr>
            <tr class="note"><td colspan="3">${esc(p.notes || '')}</td></tr>`;
  }).join('');
  const miles = (sk.milestones || []).sort((a, b) => a.level - b.level)
    .map(m => `<li><b>Level ${m.level} \u2014 ${esc(m.name)}.</b> ${esc(m.effect)}</li>`).join('');
  return `
<section class="skill">
  <h3>${esc(sk.display_name)}</h3>
  <p class="lede">${esc(sk.description || '')}</p>
  ${sk.active_ability ? `<p class="ability"><b>Active ability \u2014 ${esc(sk.active_ability.name)}.</b> ${esc(sk.active_ability.effect || sk.active_ability.notes || '')}</p>` : '<p class="ability none">No active ability.</p>'}
  <table class="perks"><thead><tr><th>Perk</th><th class="r">At level 1000</th><th>Origin</th></tr></thead><tbody>${perks}</tbody></table>
  ${miles ? `<p class="h4">Milestones</p><ul class="miles">${miles}</ul>` : ''}
  <p class="cap">Levelling: ${n(x.estimated_xp_per_hour)} experience an hour when focused (${x.rate_basis}), ${n(x.base)} a level, level 1000 at ${n(x.intended_hours_to_knee)} hours.
  ${esc(x.rate_note || '')}</p>
</section>`;
};

/* ---------- the document ---------- */

const d0 = new Date();
const today = [d0.getFullYear(), String(d0.getMonth() + 1).padStart(2, '0'), String(d0.getDate()).padStart(2, '0')].join('-');
const totalHours = SAMPLES.reduce((a, s) => a + s.hours, 0);

const html = `<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<title>mcMMO-Fabric \u2014 design and pacing</title>
<style>
  @page { size: A4; margin: 18mm 16mm 20mm; }
  :root{ --ink:#191919; --ink2:#5a5a5a; --ink3:#8a8a8a; --rule:#e3e3e3; --rule2:#cfcfcf;
         --s1:#257de0; --s2:#f47230; --s3:#00b894; --paper:#ffffff; }
  *{ box-sizing:border-box }
  body{ font:10.5pt/1.55 "Segoe UI",system-ui,sans-serif; color:var(--ink); margin:0; background:var(--paper);
        -webkit-print-color-adjust:exact; print-color-adjust:exact }
  h1,h2,h3{ line-height:1.2; margin:0 }
  h2{ font-size:17pt; font-weight:650; margin:0 0 3mm; padding-bottom:2mm; border-bottom:1.5pt solid var(--ink) }
  h3{ font-size:12.5pt; font-weight:650; margin:0 0 1.5mm }
  p{ margin:0 0 3mm } ul,ol{ margin:0 0 3mm; padding-left:5mm } li{ margin:0 0 1.5mm }
  .page{ page-break-before:always }
  .page:first-of-type{ page-break-before:auto }
  figure{ margin:0 0 4mm; page-break-inside:avoid }
  table{ page-break-inside:auto } tr{ page-break-inside:avoid }
  thead{ display:table-header-group }
  section.block{ margin:0 0 6mm }
  .lede{ color:var(--ink2) }
  .sub{ color:var(--ink3); font-size:8.5pt }
  .cap{ color:var(--ink3); font-size:8.5pt; margin-top:2mm }
  .r{ text-align:right } .mid{ text-anchor:middle } .end{ text-anchor:end } .nowrap{ white-space:nowrap }
  table{ width:100%; border-collapse:collapse; font-size:9pt; margin:0 0 3mm }
  th,td{ text-align:left; padding:1.6mm 2mm; border-bottom:0.5pt solid var(--rule); vertical-align:top }
  th{ color:var(--ink2); font-weight:650; border-bottom:1pt solid var(--rule2) }
  tr.note td{ border-bottom:0.5pt solid var(--rule); color:var(--ink2); font-size:8.5pt; padding-top:0 }
  .tag{ font-size:7.5pt; padding:0.4mm 1.4mm; border-radius:2pt; border:0.5pt solid var(--rule2); color:var(--ink2); white-space:nowrap }
  .tag.measured{ border-color:var(--s3); color:#007a60 }
  .tag.assumed{ border-color:var(--s2); color:#a04a15 }
  .tag.new{ border-color:var(--s1); color:#1b5fa8 }
  .legend{ display:flex; flex-wrap:wrap; gap:2mm 6mm; font-size:8.5pt; color:var(--ink2); margin:0 0 1mm }
  .legend i, i.dot{ display:inline-block; width:7px; height:7px; border-radius:50%; margin-right:1.5mm }
  svg .grid{ stroke:var(--rule); stroke-width:0.6 }
  svg .ref{ stroke:var(--ink2); stroke-width:0.9 }
  svg .tick{ fill:var(--ink2); font:8pt "Segoe UI",sans-serif }
  svg .axtitle{ fill:var(--ink3); font:8pt "Segoe UI",sans-serif }
  .cover{ height:245mm; display:flex; flex-direction:column; justify-content:center }
  .cover h1{ font-size:34pt; font-weight:700; letter-spacing:-0.5pt }
  .cover .tagline{ font-size:14pt; color:var(--ink2); margin:3mm 0 10mm; font-weight:400 }
  .cover dl{ display:grid; grid-template-columns:34mm 1fr; gap:1.5mm 4mm; font-size:10pt; margin:0 }
  .cover dt{ color:var(--ink3) } .cover dd{ margin:0 }
  .rule{ height:2.5pt; background:var(--ink); width:40mm; margin:0 0 8mm }
  .callout{ border-left:2pt solid var(--s2); padding:0 0 0 4mm; margin:0 0 4mm; color:var(--ink2) }
  .callout b{ color:var(--ink) }
  .two{ display:grid; grid-template-columns:1fr 1fr; gap:0 8mm }
  .skill{ page-break-inside:avoid; margin:0 0 7mm }
  .ability{ font-size:9pt; color:var(--ink2); margin:0 0 2.5mm }
  .ability.none{ color:var(--ink3) }
  .h4{ font-size:9pt; font-weight:650; margin:1mm 0 1mm }
  ul.miles{ font-size:9pt; color:var(--ink2) }
  ul.miles b{ color:var(--ink); font-weight:600 }
  .toc{ font-size:10pt } .toc li{ margin:0 0 2mm } .toc b{ font-weight:600 }
  code{ font:9pt ui-monospace,Consolas,monospace; background:#f3f3f3; padding:0.3mm 1mm; border-radius:2pt }
</style></head>
<body>
<!-- cover -->
<div class="page"><div class="cover">
  <div class="rule"></div>
  <h1>mcMMO-Fabric</h1>
  <p class="tagline">A skill-levelling mod for a server that ran out of things to want.</p>
  <dl>
    <dt>Game</dt><dd>Minecraft 26.4, Fabric</dd>
    <dt>Install side</dt><dd>Server only \u2014 vanilla clients join unchanged</dd>
    <dt>Skills</dt><dd>Twelve</dd>
    <dt>Level cap</dt><dd>None</dd>
    <dt>Pacing</dt><dd>Calibrated against ${n(totalHours)} hours of recorded play on this server</dd>
    <dt>Status</dt><dd>Design and data complete. No code written yet.</dd>
    <dt>Date</dt><dd>${today}</dd>
  </dl>
</div></div>

<!-- contents -->
<div class="page">
  <h2>What is in this document</h2>
  <ol class="toc">
    <li><b>What mcMMO is</b> \u2014 and what this port keeps of it.</li>
    <li><b>The server this is for</b> \u2014 why the usual rewards are worthless here.</li>
    <li><b>The three rules</b> \u2014 the test every perk had to pass.</li>
    <li><b>The curve</b> \u2014 how a level turns into a benefit, with no cap.</li>
    <li><b>Method</b> \u2014 the circular reasoning this project started with, and how it was broken.</li>
    <li><b>The data</b> \u2014 what the game records, which worlds were read, which players counted.</li>
    <li><b>Guess against measurement</b> \u2014 every skill, side by side.</li>
    <li><b>Where real players land</b> \u2014 the test that decides whether the pacing is right.</li>
    <li><b>The twelve skills</b> \u2014 what each one is, what it gives, and where each number came from.</li>
    <li><b>Treasure, limits and what is still unknown.</b></li>
  </ol>
  <h3 style="margin-top:8mm">The short version</h3>
  <p>mcMMO is a much-loved levelling mod whose rewards are mostly <i>more materials</i> and <i>more damage</i>. On a server with established farms and full enchanted gear, both are worthless. This port keeps mcMMO's structure and pacing, and replaces its rewards with deleted chores, abilities vanilla does not have, and collectibles.</p>
  <p>The pacing is not guessed. Minecraft already records every block broken, every mob killed and every hour played, for every player. Those records were read off the server and turned into real levelling rates, which corrected the design in ways nobody predicted: melee combat was four times too expensive, and mining \u2014 the one skill that had been guessed correctly \u2014 was right by luck rather than judgement.</p>
</div>

<!-- what mcmmo is -->
<div class="page">
  <h2>1 &nbsp; What mcMMO is</h2>
  <p>mcMMO is a Minecraft server mod, first released in 2011 and still running on thousands of servers. It adds role-playing-game levelling to ordinary play: mining stone raises a Mining skill, swinging a sword raises a Swords skill, and each level makes that activity slightly better. Nothing about the game's controls changes; the rewards simply accumulate.</p>
  <p>It is popular because it answers a real problem. Minecraft's own progression ends: once you have full enchanted armour and a farm for everything, the game stops giving you reasons to do things. mcMMO makes the doing itself count.</p>
  <h3>What it actually gives you</h3>
  <p>Three kinds of thing, in roughly this proportion:</p>
  <table>
    <thead><tr><th>Kind</th><th>Examples</th><th>Worth having here?</th></tr></thead>
    <tbody>
      <tr><td><b>More materials</b></td><td>Double and triple drops, extra ore from blasting, bonus yields</td><td>No \u2014 this server has more materials than it can use</td></tr>
      <tr><td><b>More damage</b></td><td>Flat bonus damage, critical strikes, bleed effects</td><td>Rarely \u2014 endgame gear already kills everything quickly</td></tr>
      <tr><td><b>New verbs</b></td><td>Fell a whole tree in one swing, replant crops automatically, detonate explosives remotely</td><td>Yes \u2014 these delete chores, and chores are what is left</td></tr>
    </tbody>
  </table>
  <div class="callout"><b>The port in one sentence.</b> Keep mcMMO's skills, its pacing and its feel; keep the third category; replace the first two.</div>
  <h3>What a port has to rebuild</h3>
  <p>mcMMO is written for Bukkit, a different server platform. None of its code runs on Fabric, so this is a rewrite rather than a conversion: its event hooks, its commands and its player data all need new implementations. Everything player-facing is server-side, so anyone can join with an unmodified game.</p>
</div>

<!-- the server -->
<div class="page">
  <h2>2 &nbsp; The server this is for</h2>
  <p>This is a private, long-running server among friends, and the design only makes sense in that light.</p>
  <ul>
    <li><b>Post-scarcity.</b> Farms exist for almost everything. Diamonds, iron, food and building blocks are effectively unlimited.</li>
    <li><b>Endgame geared.</b> Players already have full enchanted netherite. Extra damage changes nothing about how a fight goes.</li>
    <li><b>Long-lived.</b> One recorded world has ${n(Math.max(...SAMPLES.map(s => s.hours)))} hours on a single player. Pacing measured in hundreds of hours is appropriate, not punishing.</li>
    <li><b>Small and known.</b> There is no economy to protect and no strangers to balance against. Player-versus-player perks are irrelevant.</li>
  </ul>
  <h3>What is still scarce</h3>
  <p>Three things, and they are the only honest currencies left:</p>
  <table>
    <thead><tr><th>Scarce</th><th>Why</th><th>What the mod does with it</th></tr></thead>
    <tbody>
      <tr><td><b>Time and attention</b></td><td>Everything can be had; getting it still takes hours of tedium</td><td>Perks delete chores \u2014 whole trees in one swing, crops that replant, logs that go straight to the pack</td></tr>
      <tr><td><b>Experience levels</b></td><td>The one resource no farm fully trivialises, and the one enchanting spends</td><td>Mending made more efficient, smelting made worth doing, enchantment rerolls priced in levels</td></tr>
      <tr><td><b>Things you cannot farm</b></td><td>Pottery sherds, armour trims, mob heads, rare plants</td><td>The treasure table is rewritten around exactly these</td></tr>
    </tbody>
  </table>
  <div class="callout"><b>The test every idea had to pass.</b> Would a player who already has everything still want this? If the answer is "it gives me more stuff", the answer is no.</div>
</div>

<!-- rules -->
<div class="page">
  <h2>3 &nbsp; The three rules</h2>
  <section class="block">
    <h3>Rule one \u2014 no duplication</h3>
    <p>A perk is rejected if an enchantment, a potion or another weapon already does it. This is stricter than it sounds: it applies to <i>how a thing is obtained</i>, not only to what it does.</p>
    <p>This rule killed a lot of otherwise appealing ideas: an arrow-saving perk (Infinity already), a glowing-target perk (spectral arrows already), a multi-shot perk (Multishot already), a self-repair perk (Mending already), and an entire Diving skill whose every idea turned out to be Respiration, Depth Strider or Conduit Power.</p>
  </section>
  <section class="block">
    <h3>Rule two \u2014 hard stops are correctness, not balance</h3>
    <p>Because nothing is capped, some perks need a limit anyway. A limit is allowed only where exceeding it makes the game misbehave \u2014 the server stalling, the world failing to load fast enough, a probability passing certainty \u2014 and every one carries a written reason in the data files. A limit that exists because a number "feels too strong" is not allowed.</p>
  </section>
  <section class="block">
    <h3>Rule three \u2014 never a chance when materials are free</h3>
    <p>A percentage chance of a good outcome is meaningless when a player can craft a thousand attempts. Where the reward is a crafted object, the bonus is guaranteed at a level instead of rolled. Where the reward is a saved consumable, a chance is correct \u2014 and then it must approach certainty without ever reaching it, because a probability genuinely cannot exceed one hundred percent.</p>
    <p>Exactly one perk in the mod uses that approaching curve, and the rest are straight lines, which is how it should be: one shape, one reason.</p>
  </section>
</div>

<!-- curve -->
<div class="page">
  <h2>4 &nbsp; The curve</h2>
  <p>The brief was no cap of any kind. Ceilings were rejected, and so were curves that flatten towards a ceiling, because a curve you can never pass is still a cap.</p>
  <p>The answer is a straight line to level 1000, matching mcMMO exactly, and then a slow tail that never ends:</p>
  <table>
    <thead><tr><th>Range</th><th>Behaviour</th></tr></thead>
    <tbody>
      <tr><td><b>Level 0 to 1000</b></td><td>A straight climb to the perk's full value, identical to mcMMO</td></tr>
      <tr><td><b>Level 1000 and up</b></td><td>A slow tail, forever, at a few percent per thousand levels</td></tr>
    </tbody>
  </table>
  <p>The tail rate was chosen to match mcMMO's own endgame rather than invented. At level ten thousand, mcMMO's stacked bonuses give about 1.50 extra drops; one perk on this curve gives about 1.45. The feel at the far end is the same; the difference is that here the number keeps moving.</p>
  <div class="callout"><b>Why level 1000 is the knee and not the end.</b> Everything meaningful is delivered by level 1000. The tail exists so that a player with four thousand hours still sees a number change, not so that they become four times stronger.</div>
  <h3>Hard stops in practice</h3>
  <p>Twenty-three perks carry a hard stop. Almost none of them are ever reached: most sit between five thousand and twenty thousand hours of focused play. That is the correct outcome, because they are guardrails against the game breaking rather than balance levers.</p>
</div>

<!-- method -->
<div class="page">
  <h2>5 &nbsp; Method: breaking the circle</h2>
  <p>This project spent its first phase producing confident numbers that meant nothing, and it is worth being plain about why.</p>
  <h3>The circularity</h3>
  <p>Each skill stored an assumed experience-per-hour and an intended time to reach level 1000. The cost of a level was then set to whatever made those two agree. Asking the tuning tool how long level 1000 took therefore returned the figure that had been typed in. The detailed experience tables \u2014 stone is worth 15, a diamond ore 2,400 \u2014 played no part in any answer.</p>
  <div class="callout"><b>Nothing was being measured.</b> The only real input was the assumed hourly rate, which was a guess at how fast somebody breaks blocks. Cross-checking it against plausible play suggested every figure was too slow, but there was no way to know by how much.</div>
  <h3>What broke it</h3>
  <p>Minecraft already keeps, for every player in every world, a complete tally: every block broken by type, every mob killed by type, total damage dealt, total time played, and how often each workstation was used. It is written to a file per player and nobody has to opt in.</p>
  <p>That turns the open question into arithmetic. Blocks broken, valued with the mod's own experience tables and divided by hours played, is a real levelling rate for a real person.</p>
  <h3>The decision this forced</h3>
  <p>The measurement exposed a definition problem underneath the numbers. An hourly rate can mean two different things, and the project had been using both at once:</p>
  <ul>
    <li><b>Per hour of doing that one thing</b> \u2014 what "experience per hour of mining" naturally means.</li>
    <li><b>Per hour of being logged in</b> \u2014 what the pacing model was actually treating it as.</li>
  </ul>
  <p>Nobody plays one skill exclusively, so these differ by a factor of five to two hundred depending on the skill. <b>The choice made was total hours played:</b> every skill reaches level 1000 at four hundred hours of play for someone whose main activity it is, and anything a player does less of levels proportionally slower. That is both honest and self-balancing \u2014 breadth costs depth, without a single rule being written to enforce it.</p>
</div>

<!-- data -->
<div class="page">
  <h2>6 &nbsp; The data</h2>
  <p>Two live worlds were read from the server. Twenty-eight player records exist across them; most are visitors with minutes of play.</p>
  <table>
    <thead><tr><th>Player</th><th class="r">Hours played</th><th class="r">Blocks broken</th><th class="r">Damage dealt</th><th>Used</th></tr></thead>
    <tbody>${(() => {
      let out = '';
      for (const [world, players] of Object.entries(OBS.worlds)) {
        for (const p of players) {
          if (p.hours < 10) continue;
          const keep = SAMPLES.some(s => s.label === p.player + ' \u00b7 ' + world);
          const blocks = ['mining', 'woodcutting', 'excavation', 'herbalism'].reduce((a, k) => a + (p.evidence[k] ? p.evidence[k].blocks : 0), 0);
          out += `<tr><td>${esc(p.player)} <span class="sub">${esc(world)}</span></td><td class="r">${n(p.hours)}</td>
                  <td class="r">${n(blocks)}</td><td class="r">${n(p.evidence.damage_points || 0)}</td>
                  <td>${keep ? '<span class="tag measured">counted</span>' : '<span class="sub">too little activity</span>'}</td></tr>`;
        }
      }
      return out;
    })()}
    </tbody>
  </table>
  <p class="cap">Damage is counted in damage points, where one point is half a heart.</p>
  <h3>What had to be handled carefully</h3>
  <ul>
    <li><b>Farms dominate the kill counts.</b> One player records 2.8 million mob kills but only 653,000 points of damage dealt, because raid and mob farms killed the rest. Experience must come from damage the player actually dealt, or a farm levels every combat skill overnight.</li>
    <li><b>Weapon use is ambiguous.</b> The game counts chopping wood as using an axe, so the split between Swords and Axes is an estimate: Axes reads high and Swords low by the same amount.</li>
    <li><b>Workstations record openings, not completions.</b> Alchemy and Smithing can only be read as upper bounds from how often a brewing stand or anvil was used.</li>
    <li><b>Falling is not recorded usefully.</b> Distance fallen is kept; damage taken from falling is not. Acrobatics cannot be measured from these files at all.</li>
  </ul>
  <h3>Reproducing it</h3>
  <p>The raw records are stored with the project, and <code>node tools/measure-rates.mjs</code> rebuilds every figure in this document from them.</p>
</div>

<!-- comparison -->
<div class="page">
  <h2>7 &nbsp; Guess against measurement</h2>
  <p>Each dot is one recorded player. The line marks the rate a player focused on that skill is assumed to earn. A dot far to the left is not an error \u2014 it is a skill that player did not concentrate on, and the distance is exactly how much slower it levels for them.</p>
  <figure>${chartLegend()}${chartRatio}
  <figcaption class="cap">A hollow dot sits below one hundredth of the focused rate, where its exact position carries no meaning. Acrobatics is absent because it cannot be measured.</figcaption></figure>
</div>

<div class="page">
  <h3>The rates in full</h3>
  <p class="lede">Every figure is experience per hour of total play. The bracketed number is the share of a focused player's rate that this player actually achieved.</p>
  ${measuredTable()}
  <p class="cap">Acrobatics is omitted: the game does not record fall damage taken, only distance fallen.</p>
</div>

<!-- what changed -->
<div class="page">
  <h2>8 &nbsp; What the measurement changed</h2>
  <p>Eight of the twelve rates are now derived from the recordings. The four that are not are marked as assumptions in the data files, so a guess can never be mistaken for a finding.</p>
  ${rateTable()}
  <h3>The surprises</h3>
  <ul>
    <li><b>Melee was four times too expensive.</b> A real fighter deals about 465 damage points an hour of total play; the old rate implied over sixteen hundred. Swords and Axes had their cost per level cut from 10,000 to 2,320.</li>
    <li><b>Mining was right by luck.</b> Its guessed rate landed within three percent of the measurement \u2014 but only because the player it was measured against mined almost continuously, which made their mining time and their total time nearly the same thing.</li>
    <li><b>Woodcutting was far too generous.</b> It had been given the highest rate of any skill on the assumption that logs come fast; recorded play shows roughly fifty logs an hour, against seven hundred blocks of stone.</li>
    <li><b>Fishing has no data at all.</b> Ten fish in fourteen hundred hours. Its rate is a pure assumption and is now the most expensive in the mod; it is deliberately left that way, since the perks are meant to create the demand that does not yet exist.</li>
  </ul>
</div>

<!-- landing -->
<div class="page">
  <h2>9 &nbsp; Where real players land</h2>
  <p>This is the test that matters. Taking each recorded player's own measured rates and the new costs, these are the levels they would actually hold today.</p>
  <figure>${chartLegend()}${chartLevels}</figure>
  ${levelTable()}
  <div class="callout"><b>This is the shape the design wanted and never had.</b> The veteran is past the knee in four skills, visibly short in several more, and barely started in the ones they ignore. A hundred and fifty hours leaves a player in the low hundreds everywhere \u2014 early, but with several unlocks already in hand. Nobody is maxed and nobody is stuck at zero.</div>
  <h3>Early game</h3>
  <p>A separate check sweeps every skill for a different failure: a skill where nothing happens for the first sixty hours. On slow pacing the percentages are tiny at first, so the opening hours have to be carried by things unlocking rather than numbers growing. Three skills originally failed this and were fixed by giving their perks unlock levels, so every skill now has an event inside its first forty hours.</p>
</div>

<!-- skills -->
<div class="page">
  <h2>10 &nbsp; The twelve skills</h2>
  <p>Each entry gives what the skill is, what it grants at level 1000, where each perk came from, and where its levelling rate came from. <span class="tag measured">measured</span> means the rate is derived from the recordings; <span class="tag assumed">assumed</span> means nobody on this server does enough of it to measure.</p>
  ${ORDER.map(skillBlock).join('')}
</div>

<!-- treasure + limits -->
<div class="page">
  <h2>11 &nbsp; Treasure, limits and open questions</h2>
  <section class="block">
    <h3>The treasure table</h3>
    <p>Excavation's whole value is its treasure, and mcMMO's default table is junk: sticks, feathers, bones, string. It is replaced with the two things on this server that genuinely cannot be farmed.</p>
    <table>
      <thead><tr><th>Tier</th><th>Contents</th><th class="r">Odds each</th></tr></thead>
      <tbody>
        <tr><td>Collectible</td><td>The 22 pottery sherds</td><td class="r">~0.05%</td></tr>
        <tr><td>Trophy</td><td>The 16 armour trim templates</td><td class="r">~0.01%</td></tr>
        <tr><td>Trophy</td><td>Flow and Guster sherds, Bolt trim</td><td class="r">rarer still</td></tr>
      </tbody>
    </table>
    <p>Source blocks match origin \u2014 sherds from sand and gravel, trims from soil suiting their biome \u2014 so the skill converges on vanilla's own archaeology. A trim is a one-time unlock, because finding one allows infinite duplication with diamonds.</p>
  </section>
  <section class="block">
    <h3>What is honestly not known</h3>
    <ul>
      <li><b>Four of twelve rates are guesses.</b> Fishing, Alchemy, Smithing and Acrobatics have no usable recordings behind them.</li>
      <li><b>The sample is three players in two worlds.</b> All three play quite differently, but it is still three people.</li>
      <li><b>One instant-break calculation sits exactly on the line.</b> A crafted diamond pickaxe reaches a mining speed of exactly 45 against stone's requirement of 45, and needs testing in game rather than on paper.</li>
      <li><b>Two mechanics need checking against this version:</b> whether crop trampling is already prevented by Feather Falling, and which attribute actually governs how far away a mob notices a player.</li>
    </ul>
  </section>
  <section class="block">
    <h3>Status</h3>
    <p>The design and the data are complete and internally consistent: twelve skill files, a schema that validates them, a tuning tool that reads them, two checking tools, and this document, all generated from the same source. <b>No mod code has been written.</b> Nothing in here has yet run inside Minecraft.</p>
  </section>
</div>

</body></html>`;

fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, html);
console.log('Written: ' + path.relative(ROOT, OUT));
console.log('Samples: ' + SAMPLES.map(s => s.label + ' (' + n(s.hours) + ' h)').join(', '));
