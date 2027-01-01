---
title: Commands
tags:
  - reference
---

There is one command, `/skills`, and everything else sits under it. The mod adds
no other commands and no aliases.

Most of it you can use freely. Two subcommands change somebody's levels, and
those are for server operators only.

## Checking your skills

| Command | What it does |
|---|---|
| `/skills` | Lists every skill with your level in it |
| `/skills <skill>` | One skill in detail: its perks and what level each unlocks at |

## Your own settings

These change things for you and nobody else. They are saved on your player and
survive death.

| Command | What it does |
|---|---|
| `/skills display on` | Show the progress line above your hotbar |
| `/skills display off` | Hide it |
| `/skills hits on` | Show perk rolls in chat as they happen |
| `/skills hits off` | Stop showing them |

> [!tip] `hits` shows you the machinery
> Turning it on prints the rolls behind each perk as you play — what fired, what
> did not, and at what chance. It is the quickest way to understand how a skill
> actually behaves, and it only ever shows your own rolls.

## Your spoil list

Tailings voids blocks you do not want while you mine. The list is yours alone;
changing it affects nobody else.

| Command | What it does |
|---|---|
| `/skills tailings` | Show your spoil list |
| `/skills tailings on` | Start voiding what is on it |
| `/skills tailings off` | Stop |
| `/skills tailings add <block>` | Add a block to your list |
| `/skills tailings remove <block>` | Take one off |
| `/skills tailings clear` | Empty the list |

## Operators only

| Command | What it does |
|---|---|
| `/skills set <player> <skill> <level>` | Set somebody's level in a skill |
| `/skills add <player> <skill> <xp>` | Give somebody experience in a skill |

These need operator level 2 — the same level the game asks for `/give` and
`/tp`. Anyone who can already hand out diamonds can hand out levels, and nobody
else can.

## Who can reach what

The permissions were audited on 1 January 2027 by reading what each command
actually does, not by trusting its name. The result:

- **Nothing you can run touches another player.** The only two commands that
  take somebody's name are the two that need operator.
- **Every other command either reads, or changes something stored on you.**
  There is no shared setting for one player to change on everyone's behalf.
- **Your spoil list is yours.** It looks like configuration and is not: it is
  saved on your player file, and it survives death.

A server running a permissions manager such as LuckPerms can grant the two
operator commands to a rank without making anybody an operator. Nothing here
works around that.

## Things that are deliberately missing

- **No reload.** Skill data is built into the mod, so changing a number means a
  new build and a restart.
- **No reset.** `/skills set <player> <skill> 0` already does it, and a second
  command whose only purpose is destroying progress is not worth a mistyped
  name.
- **No switch to turn a skill off.** A skill exists if it has a data file.
