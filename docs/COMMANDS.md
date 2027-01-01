---
title: bcMMO commands and permissions
date: 2027-01-01
author: Cameron Badger
tags: [minecraft, fabric, bcmmo, commands, permissions]
---

# Commands and permissions

Every command bcMMO adds, who may run it, and what it can reach. This is the reference the wiki's
command page is written from; if the two ever disagree, this file is right, because it is checked
against the source.

The mod registers exactly one command, `/skills`, with subcommands under it. There are no others,
no aliases, and nothing is registered under a different name.

## The permission model in one line

**Two subcommands need operator level 2. Everything else is either read-only or changes only the
caller's own settings.**

| Command | Who | What it reaches |
|---|---|---|
| `/skills` | anyone | reads: every skill, the caller's level in each |
| `/skills <skill>` | anyone | reads: one skill, its perks and unlock levels |
| `/skills display on\|off` | anyone | **the caller's own** progress line above the hotbar |
| `/skills hits on\|off` | anyone | **the caller's own** perk readout in chat |
| `/skills tailings` | anyone | reads: the caller's own spoil list |
| `/skills tailings on\|off` | anyone | **the caller's own** Tailings switch |
| `/skills tailings add <block>` | anyone | **the caller's own** spoil list |
| `/skills tailings remove <block>` | anyone | **the caller's own** spoil list |
| `/skills tailings clear` | anyone | **the caller's own** spoil list |
| `/skills set <player> <skill> <level>` | **operator, level 2** | **any player's** level |
| `/skills add <player> <skill> <xp>` | **operator, level 2** | **any player's** experience |

Level 2 is what vanilla asks for on `/give` and `/tp`, so anybody who can already hand out diamonds
can hand out levels, and nobody else.

## Why the open ones are safe to leave open

This was audited on 1 January 2027, subcommand by subcommand, by reading what each handler actually
calls rather than by reading its name.

**Nothing a non-operator can run touches another player.** The two that take a `<player>` argument
are the two that require operator. Every other subcommand either reads, or writes to state stored on
the caller.

**The personal settings really are personal.** `display`, `hits` and all five `tailings`
subcommands resolve the caller with `getPlayerOrException()` and write through Fabric's attachment
API to that player object - `player.setAttached(...)`. Nothing in that path can name a different
player, and nothing is stored server-wide, so there is no shared setting for one player to change
on everyone's behalf.

**`tailings` deserves its own sentence**, because it is the one that looks like configuration. It
is not. The spoil list decides which blocks Tailings voids *for that player*, it is saved on their
player file, and it survives death by `copyOnDeath()`. A player adding cobblestone to their own
spoil list affects nobody else, which is why it does not need operator.

**`hits` shows mechanics, not other people's business.** It prints the caller's own perk rolls -
"Critical Strikes 12% no", and so on. It reveals how the mod works, which on a private server among
friends is a feature rather than a leak, and it cannot be pointed at anyone else. If a public
server ever runs this, that is the one to reconsider.

## Why the permission check is written the way it is

It looks over-engineered and it is not. Minecraft 26.x has to describe each command's permission
rule to the client and to serialise it, so `requires` only accepts a check the game recognises. An
ordinary lambda is rejected at registration with `UnsupportedOperationException: Unsupported
predicate` - and that happens while the command tree is being built, which takes the whole world
down with it rather than just disabling the command. `PermissionProviderCheck` with
`CommandPermissionLevels.LEVEL_GAMEMASTERS` is the form the game accepts.

## What a server owner can and cannot change here

**Not in the data.** Permission levels are in the source, not in `data/skills/`. There is no config
file for them, because there are only two guarded subcommands and both are plainly administrative.

**A permissions mod can override them.** The check goes through the game's own permission provider,
so LuckPerms or anything else that implements one can grant `/skills set` to a rank without giving
it operator. Nothing here bypasses that provider.

**Note for this server specifically.** The world-context rules recorded for LuckPerms scope worlds
by their plain name. That is unrelated to these commands but catches people out, so it is worth
knowing before wiring a rank to them.

## Running them from a command block

`/skills` prints to the caller, so a command block running it writes to the block's own output
rather than to chat. The working arrangement is a command block that runs the command as the player
standing on a pressure plate, which is written up in the testing notes.

## What is deliberately not a command

- **No reload.** Skill data is packaged into the jar at build time, so changing a number means a
  rebuild and a restart. There is nothing to reload.
- **No reset.** `/skills set <player> <skill> 0` does it, and a second command that only destroys
  progress is not worth the risk of a mistyped name.
- **No per-world or per-skill switch.** A skill is on if it has a data file.
