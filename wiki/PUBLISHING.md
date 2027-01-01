# Publishing the wiki, and keeping it honest

The decision is made: **GitHub Pages.**

`HOSTING.md` holds the costing that led there and the self-hosting alternative
that was not taken. It is deliberately **not** in this repository: it records
the home network the wiki could have been served from, and that belongs
nowhere public. It sits beside this file on the author's disk.

**Nothing in this document has been committed, pushed, or created.** It is the
plan. Written 2027-01-01.

## What was true when this was written

Checked on disk, not recalled. **This is a snapshot of 2027-01-01 and parts of it
have since moved** — the rows that changed say so.

| Check | Result |
| --- | --- |
| Checkout | the working copy on the author's file share, branch `main` |
| HEAD when written | `13c7ee0` "Add the GPL-3.0 licence, matching mcMMO" |
| HEAD now | `2dc32f3` "Rework the three Forging perks, fix the spawner, cut Reforge and fishing's cost", pushed |
| `data/`, `docs/`, `mod/` | clean; the balance change landed in `2dc32f3` |
| Newest skill data | `woodcutting.json`, 2027-01-01 01:45 |
| Generated pages vs a fresh run of the generator | identical, no drift |
| Skills on disk vs pages on disk | 12 and 12, names match exactly |
| Generated pages vs the data **now** | all 12 match, regenerated against `2dc32f3` |
| Repository on GitHub | public, 814 KB, Pages not enabled, no site published |

Held uncommitted in the working tree, all of it wiki work:

    M  tools/build-wiki.mjs          damage and action XP, then the four changes below
    M  wiki/content/skills/*.md      13 files once the decimal fix landed
    ?? wiki/HOSTING.md  wiki/PUBLISHING.md  wiki/README.md
    ?? wiki/content/index.md  wiki/quartz.config.yaml
    ?? wiki/static/  wiki/styles/  wiki/tools/

## Coordination with the mod session — answered

The other session, "mcMMO Fabric 26.4 port and balance", answered on
2027-01-01. Its answers were checked against the tree, not taken on trust.

| It said | Checked |
| --- | --- |
| Same working tree, `main`, not isolated | true; its Java work is now dirty in the tree beside mine |
| Changing `fishing.json` and `smithing.json` now | true; both dirty, `base` 32000 to 8000, `reforge` perk gone |
| Nothing of its own uncommitted or unpushed | true at the time; `origin/main..main` empty |
| It stages explicit paths, never `git add .` | taken on trust, and the reason my paths are staged explicitly too |
| It edited `tools/build-wiki.mjs` earlier, in `520a7d9` | true; that fix is in the file being worked from |

It asked for the gate to **print the diff it objected to**, not just fail,
because the two faults it caught earlier were only obvious from reading what
moved. That is now how the gate behaves, and this is the reason, recorded so it
does not get optimised away later.

It also chose to regenerate and commit the pages itself as part of a balance
change, rather than have the build commit on its behalf, so that a balance
change and the pages it implies stay in one commit. This plan is built around
that choice.

### The ordering trap, and what was done about it

Its suggestion was that the wiki be committed now and that it regenerate the
pages itself later. Sound, but it would have broken on a detail: the generator
changes below were uncommitted at that moment, so a regeneration run by it
today would have put pages into its commit that no committed code produces, and
the gate would then have failed on its own commit. It has been told not to run
the generator until the generator change has landed.

The agreed sequence is therefore:

1. The generator change and the wiki are committed and pushed from here.
2. That session is told the generator has landed.
3. It pulls, regenerates, reads the diff, and commits the pages together with
   its balance change.

**This was overtaken by events, in the safest possible direction.** That session
committed and pushed its balance change as `2dc32f3` before the ping, and kept
its word: the commit carries the data, the Java and its own docs, and **not** the
wiki pages. So the repository briefly held data and pages that disagreed — which
is precisely the state the gate exists to catch, and it caught it.

The pages have now been regenerated here against the committed data and the gate
passes on all twelve. The remaining step is unchanged and simpler than planned:
the wiki and the generator are committed from here, on top of `2dc32f3`, with no
second regeneration needed by anyone.

---

## Part 1 — The three ways the wiki can go stale

This is the part worth getting right. The pages are generated, so the danger is
not that they are wrong today; it is that they quietly stop matching the mod.

| Hole | What it looks like | Caught today? |
| --- | --- | --- |
| Data changes, pages not regenerated | a balance change lands, the wiki still quotes the old figure | no |
| A page is hand-edited | someone "fixes" a number in Markdown and the next run silently reverts it | no |
| A new skill is added | the wiki never mentions it at all | **no, and a diff check will not catch this** |

The third one deserves emphasis. `tools/build-wiki.mjs` has a hardcoded list of
the twelve skills (`ORDER`, line 19) and only ever generates those. Add a
thirteenth skill to `data/skills/` and the generator ignores it, the output does
not change, and a regenerate-and-diff check passes happily while the wiki is
wrong. The front page, `wiki/content/index.md`, is hand-written, opens with the
words "Twelve skills", and lists every skill by name, so it is wrong too.

## Part 2 — What closes each hole

### Fix the generator first — DONE, uncommitted, tested

Five changes are made in `tools/build-wiki.mjs` and tested. They are **not
committed**. The first two were planned; the other three came out of testing,
which is the argument for testing. What was done:

1. **Read the directory instead of trusting the list.** Take the skill ids from
   `data/skills/*.json`, ignoring names that start with `_` (which is how
   `_treasure.json` is excluded today). Keep `ORDER` only to decide what comes
   first, and append anything it does not mention rather than dropping it.
2. **Add a `--check` mode.** With that flag the generator writes nothing and
   exits non-zero if any page would change, printing a unified diff of what it
   objected to rather than only naming the file. This is what the build calls,
   so the check and the generation can never disagree — they are the same code.

The second is what makes the guard trustworthy. A separate checking script
would be a second implementation of the same rules, and those drift.

3. **Whole numbers stop printing a trailing decimal.** The balance change
   exposed a formatting fault: with fishing at 8,000 XP a level, the summary row
with fishing at 8,000 XP a level, the summary row read "about 10.0 levels",
   and now reads "about 10 levels". It changes no page at the current data,
   which was confirmed, so it costs nothing today and stops a figure reading
   badly later.
4. **Decimal points are no longer read as sentence ends.** This one was a real
   bug with four pages already published wrong; it has its own section below.
5. **Paths are anchored to the script, not to the current directory.** The
   command `README.md` documented, `node ../tools/build-wiki.mjs` from `wiki/`,
   crashed inside `readdir` with nothing to say about why, because the generator
   resolved `data/skills` against whatever directory it was run from. It now
   resolves against its own location and works from the repository root, from
   `wiki/`, and from anywhere else; and a missing data folder now says so in
   words instead of throwing.

#### A bug the balance change exposed

Checking the generator against the final data turned up a fault that had nothing
to do with publishing and everything to do with trusting the pages.

`stripRationale` split each note into sentences on any full stop, including the
one inside a decimal, and it used `match()`, which silently discards whatever it
fails to match. A note containing a figure like `3.14` therefore lost every word
between the previous full stop and that decimal, with no warning. Four pages
were affected and are committed in `520a7d9` in mangled form:

| Page | What players were reading |
| --- | --- |
| woodcutting, Rhythm | "refreshed on each log. **0, so instant breaking needs**" — "A log is hardness 2." eaten |
| axes, Critical Strikes | the paragraph *began* "**5% at level 1000.**", the tail of "37.5%" |
| alchemy, Catalysis | "...at level 1000. **0x.**", a fragment of "4.0x" left as its own sentence |
| smithing, Forging Mastery | "...for life. **20, which is 43 per cent more**", eating "Fortune V averages 3.14 drops an ore against Fortune III's 2." |

Fixed by guarding decimals before splitting, and by splitting rather than
matching, which also stops a final sentence with no closing punctuation being
dropped.

One second-order effect, recorded because it is a behaviour change and not only
a repair: with whole sentences restored, the rationale filter sees them whole.
The axes note opens with an mcMMO comparison that is now correctly dropped,
where before a decapitated fragment survived the filter precisely because it no
longer contained the word that the filter looks for. Each of the four was read
rather than counted, and all four improved.

#### What was tested

Run against a clean clone of `13c7ee0` so the result is what the build would
see, not what this messy working tree shows.

| Case | Expected | Result |
| --- | --- | --- |
| The wiki as it will be committed, against committed data | pass | 12 pages match, exit 0 |
| The live tree, with the balance change half-made | fail, with a readable diff | exit 1, printed the 32,000-to-8,000 change and the dropped perk |
| One figure hand-edited in a page | fail, showing the edit | exit 1, printed the edited row |
| A thirteenth skill with no page | fail, naming the skill | exit 1, "tridents has a data file but no page" |
| That skill given a page, front page left alone | fail on the front page | exit 1, "never links: tridents", "should say thirteen skills" |
| That skill fully wired up | pass | 13 pages match, exit 0 |

The second row is worth reading twice: the gate caught a real, in-flight
balance change on its first live exposure, and printed the figures that moved.
That is the behaviour it was asked for.

One consequence to expect: running `node tools/build-wiki.mjs --check` in the
shared working tree **fails right now, correctly**, because the skill data has
been changed and the pages have not been regenerated. That is the gate telling
the truth about a tree mid-change, not a fault.

### If the gate is ever widened, count both keys

A note from the mod session, recorded because it is the kind of mistake this
gate could make. Its own perk census compared 50 perks declared in code against
44 in the data and reported six missing. The six were not missing: active
abilities live under `active_ability`, not in `perks`, and the script only read
`perks`.

Nothing in `--check` does this today — it compares the data against the pages,
not against the code, and the generator already renders abilities from
`active_ability`. But if the check is ever widened to compare data against code,
it must read both keys. A checker that cries wolf gets ignored, which is worse
than not having one.

### Guard the front page too

`index.md` is hand-written on purpose; it is prose, not data. But two things in
it are facts that can rot: the skill count and the list of names. `--check`
therefore also fails when the set of skill names in `data/skills/` does not
match the set of `[[skills/...]]` links in `index.md`, and when the spelled-out
count is wrong. That keeps the prose hand-written while making the factual
parts unable to lie. Both checks are built and tested; they are skipped when a
single skill is named on the command line, since the front page is only
meaningful against the whole set.

### Then the build enforces it

The publish workflow runs `node tools/build-wiki.mjs` before it builds, so
**the published site is always generated from the data in that commit**,
whatever is committed under `wiki/content/skills/`. That alone means the live
site cannot be stale.

The committed pages are kept anyway, and guarded, for one reason worth stating:
a balance change's diff then shows what players will actually read. That is a
real review artifact, and losing it would be a loss.

### And a local hook, so CI is not the first to tell you

A repository hook that regenerates on commit turns "CI failed an hour later"
into "the files were already correct". Shared via `core.hooksPath` so it travels
with a clone.

---

## Part 3 — The files to add

None of these exist yet.

### `.github/workflows/publish-wiki.yml` — written

**The workflow is the file, not a copy in this document.** Read
`.github/workflows/publish-wiki.yml`. An earlier draft of it lived here and in
`HOSTING.md`, and keeping three copies in step is how a build gets published
from the wrong one.

What it does, in order: check that the committed pages match the data, generate
them, clone Quartz at a pinned tag, copy the config, skin, tiles and content
onto it, build, and upload.

Four things about it were settled by testing rather than by reading the docs:

1. **`npm ci` works.** Quartz ships a `package-lock.json` at `v5.6.0`,
   confirmed against the GitHub API, so the faster and stricter install is
   safe.
2. **`npx quartz plugin install` is kept even though it is a no-op here.** Run
   against this config it prints "No Git or local plugins to install", because
   every plugin named is already a dependency. It stays so that adding a
   community plugin later does not silently fail to install.
3. **The action versions must be one generation.** The first draft paired
   `upload-pages-artifact@v3` with `deploy-pages@v5`, which is a mismatch.
   All four are now on their current majors: checkout 7, setup-node 7,
   upload-pages-artifact 5, deploy-pages 5.
4. **Quartz's `CNAME` file is load-bearing.** Quartz writes `public/CNAME`
   from `baseUrl`. The site is served at the custom domain
   `bcmmo.minecraft.bolo-bois.com`, so that file is exactly what Pages needs
   and it is kept. The workflow instead **fails the build if the CNAME is not
   that name**, because a wrong one silently unsets the custom domain on
   deploy and the site then answers only at the github.io address. This
   reversed an earlier decision: before the custom domain existed the same
   file was a false claim and was deleted. **`baseUrl` now decides the domain
   the site answers on**, which is more power than that setting usually has.

Not included, and deliberately: the caching steps Quartz's own recipe uses for
npm, plugins and social images. With thirteen pages the build is fourteen
seconds and caching is complexity for no gain. Worth adding if the wiki grows.

### `.githooks/pre-commit`

```sh
#!/bin/sh
# Regenerate the player wiki whenever the skill data or the generator changes,
# so the committed pages can never quote a figure the mod does not use.
changed=$(git diff --cached --name-only)
case "$changed" in
  *data/skills/*|*tools/build-wiki.mjs*) ;;
  *) exit 0 ;;
esac
node tools/build-wiki.mjs || exit 1
git add wiki/content/skills
```

Enabled once per clone, and the enabling is part of the checklist:

```powershell
git config core.hooksPath .githooks
```

### `CLAUDE.md` at the repository root

The repository has no `CLAUDE.md` today, only `.claude/launch.json`. This is
the piece that makes the process automatic for the other session rather than
something it has to be told each time:

```markdown
# bcMMO

## The player wiki is generated — never hand-edit it

`wiki/content/skills/*.md` is written by `tools/build-wiki.mjs` from
`data/skills/*.json`. Editing a page by hand is pointless: the next run
overwrites it, and a build check fails in the meantime.

After ANY change to `data/skills/`, or to the generator, run:

    node tools/build-wiki.mjs

and commit the regenerated pages in the SAME commit as the data change. The
publish workflow runs `node tools/build-wiki.mjs --check` and fails the build
if they disagree.

If you add a new skill, also add it to `wiki/content/index.md`, which is
hand-written prose and names every skill.
```

### `.claude/skills/wiki-refresh/SKILL.md`

For the case where an agent wants the whole job done and checked rather than
just the one command:

```markdown
---
name: wiki-refresh
description: Regenerate the player wiki from the mod's skill data and verify it. Use after any change to data/skills/*.json, to tools/build-wiki.mjs, or when a new skill is added, and before committing a balance change.
---

1. Run `node tools/build-wiki.mjs` from the repository root.
2. Run `node tools/build-wiki.mjs --check` and confirm it exits zero.
3. Read `git diff wiki/content/skills/` and check the changed figures are the
   ones the balance change intended. A figure that moved and should not have is
   a data bug, not a wiki bug.
4. If a skill was added or removed, update `wiki/content/index.md` by hand: the
   count in its first line and the list of links.
5. Commit the regenerated pages together with the data change, never separately.
```

---

## Part 4 — Order of operations

Deliberately staged so nothing is public until it has been seen working.

1. **Wait for the mod session** to confirm the checkout and that it holds no
   uncommitted work. Nothing before this.
2. **Fix the generator** — directory listing, `--check` mode, the `index.md`
   checks. Run it, confirm no drift, confirm a deliberately broken case fails.
3. **Set `baseUrl`** — done, and then corrected. It is now
   `bcmmo.minecraft.bolo-bois.com`, the custom domain chosen when Pages was
   switched on. It was briefly `cameronbadger.github.io/bcMMO`, which made
   every canonical link and every sitemap entry point at an address that
   redirects away.
4. **Commit** the wiki, the generator changes, the hook, `CLAUDE.md` and the
   skill. One commit for the wiki, one for the publishing machinery.
5. **Push.** The workflow is not yet active because Pages has not been turned
   on, so this publishes nothing.
6. **Turn on Pages** in the repository settings, source "GitHub Actions". This
   is a settings change on a public repository and is the user's to make.
7. **Run the workflow by hand** (`workflow_dispatch`) and watch it pass.
8. **Check the live default address**, specifically a page one level deep:
   `https://bcmmo.minecraft.bolo-bois.com/skills/mining` must return 200,
   and the sidebar and search must work from it.
9. **Only then** decide the custom domain. That is a separate step and needs a
   DNS record at Porkbun plus a `baseUrl` change and a rebuild.

## Part 5 — What needs a decision

- **The address.** Settled: `bcmmo.minecraft.bolo-bois.com`, chosen when
  Pages was switched on. The github.io default would also have worked
  immediately; the custom name is one DNS record and a rebuild, and can be done
  later without redoing anything.
- **Who regenerates.** Whether the mod session regenerates and commits the
  pages itself, or the build does it. This plan assumes the former, with the
  build checking, because it keeps the reviewable diff.
- **Turning Pages on.** A repository settings change, and a public one.

## Checklist

- [x] The mod session has confirmed its checkout. `main` is NOT settled: it is
      mid-change on two data files and on the Java alongside them.
- [x] `tools/build-wiki.mjs` reads the skills directory, not a fixed list.
- [x] `node tools/build-wiki.mjs --check` exits zero on a clean tree.
- [x] `--check` exits non-zero after a deliberate one-character edit to a page.
- [x] `--check` exits non-zero when a skill has no page.
- [x] Quartz `v5.6.0` is confirmed to exist as a tag.
- [x] `baseUrl` is `bcmmo.minecraft.bolo-bois.com`, matching the custom domain.
- [ ] `git config core.hooksPath .githooks` has been run in this clone.
      The hook itself is still only a draft in this document.
- [x] The workflow has run on a real push. Every build step passed on GitHub's
      own runners: the drift check, `npm ci`, `quartz plugin install`, the
      pinned clone, the assembly, the build, the CNAME removal and the upload.
- [x] `https://bcmmo.minecraft.bolo-bois.com/skills/mining` returns 200, with a
      Let's Encrypt certificate issued 2027-01-01.
- [ ] The sidebar and the search both work from that page.
