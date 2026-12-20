# Book UI CustomNPCs Dictionary

A NeoForge addon for **Book UI API** that adds an in-game bestiary for **CustomNPCs**.  
Browse saved NPCs in the Book UI inventory book, unlock mob entries by defeating them, and discover drops only when they actually drop.

## Features

- Bestiary page inside the Book UI inventory book.
- Category map with mob cards, connection lines, drag-to-pan, and mouse-wheel zoom.
- Mob cards with 3D model preview, name/title, health, XP, drops, and drop chances.
- Custom **Info** tab for admin-written lore/notes.
- Per-player progress saved permanently (kept after death).
- **Lost Page** item for manually unlocking a mob entry and its configured drops.

## For Players

- Open your inventory and switch to the Book UI bestiary page.
- Unknown mobs appear as `?`.
- Kill an NPC to unlock its entry.
- A drop is revealed only after that item actually drops for you.
- Browse categories, click a mob card to open details, and use the back button to return.
- If the server has no categories, the full mob list is shown.

## For Operators (OP)

Manage the bestiary directly in-game:

- Create, edit, and delete categories.
- Set category name, icon, visibility, background (color/texture), parallax, and line style.
- Visibility options: **Always** or **After killing a mob from the category** (including note unlocks).
- Layout mode (compass button): drag cards, click two cards to link/unlink, RMB a card to remove it from the category.
- Add mobs to categories (moving a mob from another category is supported).
- Edit mob card content/appearance with the gear button.

## Lost Page (Bestiary Note)

- **OP (Creative):** RMB a CustomNPCs NPC to bind the note to that mob.
- **Any player:** hold **Shift + RMB** with a bound note to unlock that mob and its configured drops.
- The note is consumed on use.
- If no matching saved NPC clone is found, the note stays empty.

## Requirements

- Minecraft `1.21.1`
- NeoForge `21.1.268+`
- Book UI API `1.0.2+` *(required)*
- CustomNPCs Saved NPC Sync `1.0.0+` *(required)*
- CustomNPCs (Unofficial NeoForge, 1.21.1) *(required)*

## Server Config

`config/bookuicustomnpcsdictionary-server.toml`

```toml
tabs = [1, 2, 3]
```

This controls which saved CustomNPCs clone tabs the bestiary uses.  
Make sure the same tabs are allowed in **CustomNPCs Saved NPC Sync** (`allowedTabs`).

## Notes

- Unlocks are matched to saved CustomNPCs clones.
- Progress is stored per player on the server.
- Regular players cannot edit categories or mob cards.
