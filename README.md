# Book UI CustomNPCs Dictionary

A bestiary panel for the [Book UI API](https://github.com/b4lmor/book-ui-api) inventory book,
built on top of CustomNPCs and the CustomNPCs Saved NPC Sync addon.

Every saved NPC from the configured clone tabs (defaults to `1`, `2`, `3`) is listed, but starts
hidden behind a question mark. Killing a spawned clone unlocks its entry. Each drop stays hidden
until that exact item actually drops from the NPC for that player.

## Features

- Book UI `PANEL` page in the survival inventory (same place as the recipe book).
- Searchable, paged grid of saved NPCs.
- 3D entity preview, name, title, health and experience for discovered NPCs.
- Per-player, persistent discovery progress (survives death, stored as a player attachment).
- Drop list with item tooltips and drop chances, gated per item.
- English and Russian translations.

## Requirements

| Mod | Version |
| --- | --- |
| NeoForge | 21.1.268+ |
| Minecraft | 1.21.1 |
| [Book UI API](https://github.com/b4lmor/book-ui-api) | 1.0.1+ |
| CustomNPCs Saved NPC Sync | 1.0.0+ |
| CustomNPCs (Unofficial NeoForge) | 1.21.1+ |

The development jars are expected in `libs/`:

```
libs/bookuiapi-1.0.1-1.21.1.jar
libs/customnpcssavednpcsync-1.0.0-1.21.1.jar
libs/CustomNPCs-Unofficial-NeoForge-1.21.1.20251230.jar
```

## Configuration

The authoritative tab list is the **dictionary's server config**,
`config/bookuicustomnpcsdictionary-server.toml`:

```toml
tabs = [1, 2, 3]
```

It defaults to `1, 2, 3` and is sent to clients on login (and after a config reload), so the UI
never has its own hardcoded tab list. The Saved NPC Sync addon must allow the same tabs; its
default is also `1,2,3`:

```toml
# config/customnpcssavednpcsync-server.toml
allowedTabs = "1,2,3"
```

Tabs disabled in either config are not shown by the dictionary.

## How discovery works

- `NpcEvent.DiedEvent` from the CustomNPCs API provides the killer and the exact list of items
  that are about to drop (CustomNPCs rolls drops itself, so vanilla loot events are not used).
- The live NPC is matched to saved clones by display name, title and max health, since spawned
  clones do not keep their source tab/file in NBT.
- Progress is stored per player in the `bookuicustomnpcsdictionary:dictionary_discovered`
  attachment and synced to the client as a full snapshot.

## Dictionary notes

A `Dictionary Note` item is available in the Tools & Utilities creative tab.

- In creative mode with permission level 2+ (OP), right-click a CustomNPCs NPC to bind the note to
  the saved clone. If no clone can be matched, the note stays empty and chat reports the failure.
- The bound note shows the NPC name, title and a small rendered preview in its tooltip.
- Any player can Shift + right-click while holding a bound note to unlock that NPC and all of its
  configured drops in the bestiary at once, with one chat message.

## Building

```bash
./gradlew build
```

The resulting jar is placed in `build/libs/`.
