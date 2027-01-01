// Build the "where the experience figures come from" page and its chart, from the data.
//
//   node tools/build-experience.mjs
//
// Writes docs/EXPERIENCE.md and wiki/content/experience-rates.svg.
//
// The page is a source the wiki is rendered from, the same way docs/COMMANDS.md is: generated
// here so no figure in it can drift, reworded for players over there. The chart is emitted
// straight into wiki/content/ rather than docs/, because Quartz copies non-markdown files out
// of content/ into the built site by itself, so it needs no copy step and cannot be forgotten.
// It deliberately does NOT go in wiki/static/: the publish workflow copies only
// wiki/static/tex/*.png across, so anything else under static/ is silently left behind and
// would 404 on the live site while looking correct in the repository.

import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const SKILLS = path.join(ROOT, 'data', 'skills');

const ORDER = ['mining', 'woodcutting', 'excavation', 'herbalism', 'fishing',
               'swords', 'axes', 'archery', 'maces', 'acrobatics', 'alchemy', 'smithing'];

const S = {};
for (const id of ORDER) S[id] = JSON.parse(fs.readFileSync(path.join(SKILLS, id + '.json'), 'utf8'));
const OBS = JSON.parse(fs.readFileSync(path.join(ROOT, 'data', 'measured', 'observed.json'), 'utf8'));

const esc = t => String(t).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
const n = v => Math.round(v).toLocaleString('en-GB');

/* The recorded players with enough activity to be worth plotting, most hours first. */
const SAMPLES = [];
let totalHours = 0, totalRecords = 0;
for (const [world, players] of Object.entries(OBS.worlds)) {
  for (const p of players) {
    totalHours += p.hours;
    totalRecords += 1;
    const live = ORDER.filter(s => (p.xp_per_hour[s] || 0) > 0).length;
    if (p.hours < 10 || live < 3) continue;
    SAMPLES.push({ label: p.player + ' \u00b7 ' + world, hours: p.hours, rates: p.xp_per_hour });
  }
}
SAMPLES.sort((a, b) => b.hours - a.hours);
SAMPLES.length = Math.min(SAMPLES.length, 3);
const INK = ['#257de0', '#f47230', '#00b894'];
SAMPLES.forEach((s, i) => s.color = INK[i]);

/* ---------- the chart, as plain SVG so it needs nothing to render ---------- */

function dotPlot(rows, value, { x0, x1, refAt, refLabel, xtitle, floor }) {
  const W = 760, m = { t: 26, r: 28, b: 86, l: 124 }, rowH = 26;
  const ph = rows.length * rowH, H = m.t + ph + m.b, pw = W - m.l - m.r;
  const lo = Math.log10(x0), hi = Math.log10(x1);
  const lx = v => m.l + (Math.log10(Math.max(v, x0)) - lo) / (hi - lo) * pw;
  let g = '';
  // The chart carries its own background, and that is not decoration. Every ink in it is a dark
  // grey chosen for paper, and an SVG with no background of its own is transparent - so on a dark
  // page it renders grey on near-black and vanishes. A page can put a card behind the image and
  // the wiki does, but page styling cannot reach inside an <img>, so a chart that depends on its
  // host to be legible is a chart that breaks the first time it is embedded somewhere else.
  g += `<rect x="0" y="0" width="${W}" height="${H}" rx="6" fill="#ffffff" stroke="#e5e7eb"/>`;
  g += `<style>
    .grid{stroke:#d7dbe0;stroke-width:.6}
    .ref{stroke:#6b7280;stroke-width:1.1;stroke-dasharray:4 3}
    .tick{fill:#6b7280;font:11px system-ui,sans-serif}
    .lab{fill:#374151;font:11px system-ui,sans-serif}
    .axtitle{fill:#6b7280;font:11px system-ui,sans-serif}
    .mid{text-anchor:middle} .end{text-anchor:end}
  </style>`;
  for (let d = Math.ceil(lo); d <= hi + 1e-9; d++) {
    const v = Math.pow(10, d), x = lx(v);
    g += `<line x1="${x.toFixed(1)}" x2="${x.toFixed(1)}" y1="${m.t}" y2="${m.t + ph}" class="grid"/>`;
    g += `<text x="${x.toFixed(1)}" y="${m.t + ph + 16}" class="tick mid">${v >= 1 ? n(v) : v}\u00d7</text>`;
  }
  const rx = lx(refAt);
  g += `<line x1="${rx.toFixed(1)}" x2="${rx.toFixed(1)}" y1="${m.t}" y2="${m.t + ph}" class="ref"/>`;
  g += `<text x="${rx.toFixed(1)}" y="${m.t - 8}" class="tick mid">${esc(refLabel)}</text>`;
  rows.forEach((r, i) => {
    const y = m.t + (i + 0.5) * rowH;
    g += `<text x="${m.l - 10}" y="${(y + 4).toFixed(1)}" class="lab end">${esc(r.label)}</text>`;
    SAMPLES.forEach(smp => {
      const v = value(r.id, smp);
      if (v == null) return;
      const clamped = floor && v < floor;
      g += `<circle cx="${lx(v).toFixed(1)}" cy="${y.toFixed(1)}" r="4.5"`
        + ` fill="${clamped ? 'none' : smp.color}"`
        + ` stroke="${clamped ? smp.color : '#ffffff'}" stroke-width="1.6"/>`;
    });
  });
  g += `<text x="${(m.l + pw / 2).toFixed(1)}" y="${m.t + ph + 40}" class="axtitle mid">${esc(xtitle)}</text>`;
  SAMPLES.forEach((s, i) => {
    const x = m.l + i * 210, y = m.t + ph + 62;
    g += `<circle cx="${x + 5}" cy="${y - 4}" r="4.5" fill="${s.color}" stroke="#ffffff" stroke-width="1.6"/>`;
    g += `<text x="${x + 16}" y="${y}" class="lab">${esc(s.label)} \u2014 ${n(s.hours)} h</text>`;
  });
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${W} ${H}" width="100%"`
       + ` role="img" aria-label="${esc(xtitle)}">${g}</svg>\n`;
}

const rows = ORDER.filter(id => id !== 'acrobatics').map(id => ({ id, label: S[id].display_name }));
const svg = dotPlot(rows,
  (id, smp) => { const r = smp.rates[id] || 0; return r ? r / S[id].xp.estimated_xp_per_hour : null; },
  { x0: 0.005, x1: 3, floor: 0.01, refAt: 1, refLabel: 'the focused rate',
    xtitle: 'Measured rate \u00f7 the rate a focused player is assumed to earn (logarithmic)' });

const CHART = path.join(ROOT, 'wiki', 'content', 'experience-rates.svg');
fs.mkdirSync(path.dirname(CHART), { recursive: true });
fs.writeFileSync(CHART, svg);

/* ---------- the page ---------- */

const measured = ORDER.filter(id => (S[id].xp.rate_basis || '').startsWith('measured'));
const assumed = ORDER.filter(id => (S[id].xp.rate_basis || '') === 'assumed');
const hoursTo1000 = id => Math.round(1000 * S[id].xp.base / S[id].xp.estimated_xp_per_hour);

let md = `---
title: Where the experience figures come from
date: ${OBS.generated}
author: Cameron Badger
tags: [minecraft, fabric, bcmmo, pacing, methodology]
---

# Where the experience figures come from

Generated by \`tools/build-experience.mjs\` from the skill files and the recorded statistics. Do not
edit it by hand: the next run overwrites it.

Every figure below comes out of \`data/skills/*.json\` and \`data/measured/observed.json\`. If a number
here is wrong, the data is wrong, and fixing the data fixes this page.

## The short answer

**Every skill is meant to reach level 1000 at about four hundred hours of total play, for somebody
whose main activity it is.** Two skills deliberately do not, and they are named below.

Two numbers decide a skill's pace, and both are in its own file:

- **\`base\`** - what one level costs, in experience. Every level costs the same; there is no curve.
- **\`estimated_xp_per_hour\`** - how much experience an hour of that activity earns.

Level 1000 therefore takes \`base x 1000 / rate\` hours, and that is the figure the wiki quotes. It is
computed, not stored, so a skill whose cost is retuned cannot keep advertising its old pace.

## What "hours" means, and why it matters

**Hours mean total time played, not hours spent on that skill.** That is the one thing most likely
to be misread, and every figure here depends on it.

The game records total play time and what a player did; it does not record how that time was split.
So a rate of ${n(S.mining.xp.estimated_xp_per_hour)} an hour for Mining does not mean somebody mining flat out for an hour. It means
a player whose main activity is mining, across all their play - including the walking, building,
dying and standing around that real play is mostly made of. A player who mines half as much levels
half as fast, which is the intended behaviour rather than a rounding error.

## The evidence

**${n(totalHours)} hours of recorded play, across ${totalRecords} player records on two servers.** These are vanilla
statistics copied off the servers, not a simulation and not a guess.

Of the twelve skills, **${measured.length} rates are derived from those statistics and ${assumed.length} are stated assumptions**.
An assumption is marked \`rate_basis: assumed\` in its own file and is flagged as such on the pacing
page, because a figure nobody measured should not be presented as one that somebody did.

### How real play compares to the assumption

The chart plots each skill's measured rate divided by the rate a focused player is assumed to earn.
A dot on the dashed line is a player earning exactly the design rate. A dot to the left is somebody
who did less of that activity than the design assumes; to the right, more. Hollow dots are pinned at
the left edge and mean "barely touched it" rather than zero.

![Measured rates against the design assumption](../wiki/content/experience-rates.svg)

<!-- The link above is correct from docs/. A wiki page in wiki/content/ references it as a
     sibling instead: ![...](experience-rates.svg) -->

Most dots sit left of the line, and that is the point rather than a problem: the design rate
describes somebody whose main activity a skill is, and most recorded play is somebody doing
something else. The skills where a dot sits near or past the line are the ones that player actually
specialised in.

## Every skill, and where its rate came from

| Skill | A level costs | Earns per hour | Level 1000 | Basis |
|---|---|---|---|---|
`;
for (const id of ORDER) {
  const x = S[id].xp;
  md += `| ${S[id].display_name} | ${n(x.base)} | ${n(x.estimated_xp_per_hour)} | `
     + `${n(hoursTo1000(id))} h | ${x.rate_basis || 'unstated'} |\n`;
}

md += `
### Why each one says what it says

`;
for (const id of ORDER) {
  const x = S[id].xp;
  md += `**${S[id].display_name}** - *${x.rate_basis || 'unstated'}.* ${x.rate_note || 'No note recorded.'}\n\n`;
}

const off = ORDER.filter(id => hoursTo1000(id) !== 400);
md += `## The deliberate exceptions

Ten of the twelve reach level 1000 at four hundred hours. ${off.length === 0 ? 'None are off that pace.' :
  'These are not, and each is a decision rather than an oversight:'}

`;
for (const id of off) {
  const why = (S[id].xp._base_comment || '').trim();
  md += `- **${S[id].display_name}, about ${n(hoursTo1000(id))} hours.** ${why || 'No reason recorded in the data, which is itself worth fixing.'}\n`;
}

md += `
## What is not in the figures

- **Acrobatics is left out of the chart.** The game records distance fallen but not damage taken
  from it, so there is nothing to measure against and plotting it would imply a precision that does
  not exist.
- **No rate accounts for a farm.** A tree farm or a mob grinder earns faster than any figure here,
  and woodcutting in particular has no fading source, so a tree farm is the fastest woodcutting in
  the game. That is accepted on this server rather than balanced against.
- **Nothing here is a simulation.** Where a figure could not be measured it says so, rather than
  being modelled and presented as evidence.
`;

fs.writeFileSync(path.join(ROOT, 'docs', 'EXPERIENCE.md'), md);
console.log('wrote docs/EXPERIENCE.md and wiki/content/experience-rates.svg');
console.log('  %d hours across %d records; %d measured, %d assumed; %d off the 400-hour pace',
  Math.round(totalHours), totalRecords, measured.length, assumed.length, off.length);
console.log('  samples plotted: %s', SAMPLES.map(s => s.label).join(', '));
