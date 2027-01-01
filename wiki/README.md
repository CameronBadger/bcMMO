# Player wiki

The player-facing wiki for bcMMO. Skill pages are generated from the same JSON
in `data/skills/` that the mod loads, so the numbers on the site and the numbers
the server runs can never drift apart — and since 2027-01-01 a build check makes
that a rule rather than a hope.

The mod was renamed from mcMMO-Fabric to bcMMO. Its internal id is still
`mcmmo_fabric` and has to be, because that string is written into player files;
see `docs/ISSUES.md`. Only the project's name changed.

## Layout

    content/index.md   The front page. Hand-written prose, but its skill count
                       and its list of skill names are checked; see below.
    content/commands.md      Hand-written. Checked against docs/COMMANDS.md, so
                       a command added to the mod reaches the wiki or the build
                       fails.
    content/pacing.md        Generated. Cost, rate and hours to level 1000 for
                       every skill, plus where each rate came from.
    content/differences.md   Generated from the `origin` each perk and ability
                       carries. Counts and lists what is new, taken from mcMMO
                       and changed.
    content/experience.md    Generated. The evidence behind the figures; its
                       hours and record counts are counted out of
                       data/measured/observed.json rather than restated.
    content/experience-rates.svg  The chart, emitted here by the mod side. It
                       must live in content/, not static/ - the publish
                       workflow copies only named files out of static/, so
                       anything else there looks right and 404s on the site.
    content/skills/    One page per skill. Generated. Never edit by hand.
    quartz.config.yaml Site settings, palette and fonts.
    styles/custom.scss The "Signpost" skin: plank header, grass rules, panels.
    static/tex/        16x16 tiles drawn for this theme. Not game files.
    static/icon.png    The site icon: the Bolo Bois mascot, drawn at 16x16 and
                       scaled to 192 so the 48px favicon Quartz derives from it
                       divides evenly. The publish workflow copies this over
                       Quartz's own static/icon.png, which is how the icon is
                       set; there is no configuration for it.
    tools/make_tiles.py  Redraws the tiles from scratch (needs Pillow).
    tools/make_icon.py   Redraws the icon. `--all` also writes the rejected
                       backgrounds (grass, oak, pale) for comparison.
    tools/stage_site.py  Rewrites links for a host that serves exact paths only.
                       Needed for the Claude artifact preview. NOT needed for
                       GitHub Pages, which appends .html itself, and the staged
                       copy must not be published at a domain root.
    HOSTING.md         Where the wiki should live, and the costing that decided it.
    PUBLISHING.md      How it gets published, and how it is stopped from drifting.

## Regenerating the skill pages

Run it from anywhere; it finds the project from its own location.

    node ../tools/build-wiki.mjs           # every skill in data/skills/
    node ../tools/build-wiki.mjs mining    # just one
    node ../tools/build-wiki.mjs --check   # write nothing; fail if out of date

The skill list is read from `data/skills/`, not held in the generator, so adding
a skill cannot leave it without a page.

Never edit anything under `content/skills/` by hand. Two things happen if you
do: the next run overwrites it, and in the meantime `--check` fails the build
and prints the diff it objected to.

## Before you commit

Run the generator and commit the pages **in the same commit as the data change
that caused them**. The publish workflow runs `--check` and refuses a build
where the committed pages disagree with the committed data, so a balance change
that skips this fails on push.

`--check` fails for five reasons, each with its own message:

- a page is not what the data produces, printed as a diff;
- a skill has a data file but no page at all;
- `content/index.md` has the wrong skill count or is missing a skill's link;
- `content/commands.md` and `docs/COMMANDS.md` list different commands;
- any page names a file in this repository.

That last one exists because a balance note once said "the shared treasure
table in `data/skills/_treasure.json`" and that sentence was live on the public
site. `stripPaths` removes the paths it recognises; the check refuses to
publish any it did not.

## Building the site

Quartz is not vendored here. Clone it next to this folder, then point it at
these files:

    git clone --depth 1 --branch v5.6.0 \
        https://github.com/jackyzha0/quartz quartz-build
    cd quartz-build
    npm install
    cp ../quartz.config.yaml .
    cp ../styles/custom.scss quartz/styles/custom.scss
    mkdir -p quartz/static/tex && cp ../static/tex/*.png quartz/static/tex/
    rm -rf content && cp -r ../content content
    npx quartz build --serve        # http://localhost:8080

`baseUrl` in `quartz.config.yaml` is the published address,
`bcmmo.minecraft.bolo-bois.com`, not the preview one. It feeds the canonical links,
the sitemap and the preview cards; `--serve` ignores it. Internal links are
emitted relative, so the site works at a subpath too if it ever moves to one.

Quartz also writes `public/CNAME` from `baseUrl`, and on this site that is
exactly the file GitHub Pages needs to keep the custom domain. **Changing
`baseUrl` therefore changes the domain the site answers on.** The publish
workflow fails the build if the emitted CNAME is not the expected name,
because a wrong one silently unsets the domain on deploy.

Node 22.22 is the minimum; the publish workflow uses 24. The version is pinned
on purpose, so an upstream change cannot break a build that worked yesterday;
`PUBLISHING.md` explains the trade.

The output is a plain `public/` folder. Any static host will serve it, and on
GitHub Pages no rewrite rule is needed because Pages appends `.html` itself.

## Theme notes

The skin is the "Signpost, type set" look: an oak plank band across the top of
every page, a grass strip under each section heading, and a deepslate footer.

Three faces do three jobs, and the split is deliberate:

- Pixelify Sans carries the page title, the site name and the small uppercase
  labels. It is the voice of the site.
- Lora sets the body text and the section headings inside it. The pixel face
  loses too much of each letter at heading sizes to read at a glance.
- IBM Plex Mono sets every figure in a table, with even-width digits, so a
  column of numbers lines up and a 3 cannot be mistaken for an 8.

The tiles were drawn for this design rather than taken from the game; drop your
own extracted textures into `static/tex/` under the same names to swap them.

## How a skill is paid

Every skill now gets a "What earns XP" section; the generator picks the shape
from whichever key the data carries:

- `xp.sources` - paid per block broken (mining, woodcutting, excavation,
  herbalism).
- `xp.per_damage_point` with `xp.target_multipliers` - paid per point of damage
  dealt, multiplied by the target (swords, axes, archery, maces). The table
  shows the multiplied figure, not the raw multiplier.
- `xp.action_values` - paid per action (fishing, alchemy, acrobatics,
  smithing).

`xp.denied_sources` becomes a "What earns nothing" list, and `xp.payout_limits`
a pacing notice. Action keys get player-facing names from the ACTIONS table in
the generator; a key with no entry falls back to its own words, so a new action
still renders.

## Still missing

- No cross-skill page yet comparing the fastest way to earn in each skill.
- `content/index.md` groups Acrobatics and Alchemy under "Crafting", which is a
  stretch for both. The grouping is hand-written and nothing checks it.
- The design-rationale filter still works by matching keywords in each note
  (see `stripRationale`). A `player_note` field in the skill data would replace
  guesswork with intent. The generator's own comment calls the filter a stopgap.
