# TheArchive-Core

## Commits

Use [Conventional Commits](https://www.conventionalcommits.org/) for every commit:

```
<type>(<scope>): <description>
```

- Write the description in lowercase imperative mood ("add", "fix", "make"), with no period at the end.
- Say what changed from the player's or developer's point of view, e.g. `feat(enchanttable): add the Lifesteal enchant`.
- Add a body (after a blank line) when the reason for the change isn't obvious.

### Types

| Type       | Use for                                                        |
|------------|----------------------------------------------------------------|
| `feat`     | New behaviour or content: classes, abilities, items, commands, menus |
| `fix`      | Bug fixes                                                      |
| `balance`  | Number tweaks (damage, cooldowns, speeds) with no new behaviour |
| `refactor` | Code restructuring with no behaviour change                    |
| `style`    | Text, lore, colours, formatting of messages or items           |
| `perf`     | Performance improvements                                       |
| `chore`    | Build, config, admin/test-only commands, dependencies          |
| `docs`     | Documentation only                                             |
| `revert`   | Reverting an earlier commit                                    |

### Scopes

The scope is the part of the game the change touches, in lowercase with no spaces:

- **A class:** `tnt`, `squid`, `witch`, ...
- **A system:** `game`, `projectile`, `cooldown`, `doublejump`, `itemdrops`, `npcs`, `bots`, `customgames`, `cosmetics`, `scoreboard`, `tablist`, `commands`
- **A gamemode:** `classic`, `frenzy`, `duels`, `flagwars`, `skywars`, `crystalwars`, `parkour`, `fishing`

For a change that touches two scopes the same way, list both: `feat(blaze,wither): ...`. If a change touches more than two, it is usually more than one change (see below).

## One logical change per commit

Split your work into several commits, one for each logical change. Each commit should be easy to describe in a single line and easy to revert on its own.

Instead of one commit that mixes unrelated changes and has no type:

```
ClassUpdate: Squid and Witch back to their original versions, TNT thrower credit, projectile block edge hits, NPC show fix
```

Split into separate commits instead:

```
revert(squid): restore the original Squid class
revert(witch): restore the original Witch class
feat(tnt): give kill credit to the player who threw the TNT
fix(projectile): register hits on block edges
fix(npcs): show NPCs to players correctly
```

If your description needs "and" or a comma-separated list of unrelated things, split the commit.

When one file contains changes that belong in different commits, run `git add -p <file>`. Git shows each changed block ("hunk") one at a time and asks whether to stage it: `y` stages it, `n` skips it, `s` splits it into smaller hunks. Commit what you staged, then run it again for the next change. IntelliJ does the same thing with the checkboxes next to each change in the Commit window.
