# Book UI CustomNPCs Dictionary

An addon for **Book UI API** that adds a CustomNPCs bestiary to the game.  
It shows saved CustomNPCs in an in-game book inside the inventory, where players can browse mob models, info, drops, and unlock progress.

## What a regular player sees

- A bestiary page in the Book UI inventory book.
- A list of categories (if the server has categories). Inside a category, mobs are shown as cards on a map.
- Unknown mobs are hidden behind a question mark.
- A mob is unlocked after you kill that NPC.
- Each drop is unlocked separately — only when that item actually dropped for you.
- For an unlocked mob, you can view:
  - a 3D model;
  - name and title;
  - health and experience;
  - drops and drop chances;
  - the **Info** tab (if an admin filled it in).
- Progress is saved per player and is not lost after death.

## Categories

- The main page shows categories with an icon and name.
- Inside a category, mob cards are connected with lines. You can drag the view with LMB and zoom in/out with the mouse wheel.
- Click a card to open the mob. Use the back arrow to return to the previous screen.
- A category can be visible always, or only after killing a mob from that category (depending on server settings).
- If the server has no categories yet, regular players see the full mob list instead.

## Bestiary Note item

The mod adds a **Lost Page** (Bestiary Note) item.

- **Operator (Creative mode, OP):** right-click a CustomNPCs NPC to write that mob into the note.  
  If a matching saved NPC cannot be found, the note stays empty and a chat message explains the failure.
- A bound note shows the mob name, title, and a model preview in its tooltip.
- **Any player:** hold **Shift + RMB** with a bound note to unlock that mob and all of its configured drops in the bestiary.  
  The note is consumed after use.

## What an operator (OP) can do

Operators can manage the bestiary directly from the in-game UI:

- Create categories and open the full list of all mobs.
- Edit a category:
  - name;
  - icon;
  - visibility (always / after killing a mob from the category);
  - background (color or texture);
  - background parallax;
  - connection lines (color, thickness, dash, wave).
- Arrange mob cards in a category:
  - enable layout mode with the compass button;
  - drag cards with LMB;
  - click two cards to create/remove a connection;
  - RMB a card in layout mode to remove the mob from the category;
  - exit layout mode by pressing the compass button again.
- Add mobs to a category (if a mob is already in another category, it will be moved).
- Delete a category (requires a second press to confirm).
- Open mob card settings (gear button) and edit the card data/appearance available in the mod.

Regular players cannot change categories, cards, or settings.

## Requirements

- Minecraft 1.21.1
- NeoForge 21.1.268+
- Book UI API
- CustomNPCs (Unofficial NeoForge, 1.21.1)
- CustomNPCs Saved NPC Sync

## Server setup

The main list of saved NPC tabs is set in the server config:

`config/bookuicustomnpcsdictionary-server.toml`

```toml
tabs = [1, 2, 3]
```

This list is used by the bestiary as the source of NPC tabs.  
Make sure the same tabs are allowed in the **CustomNPCs Saved NPC Sync** config (`allowedTabs`), otherwise NPCs from those tabs will not be available.

## Notes

- The bestiary shows NPCs from allowed CustomNPCs saved clone tabs.
- If a mob or drop is still hidden, the player has not met the unlock condition yet (kill the mob, or get that item as an actual drop).
- Binding a note requires a matching saved NPC clone; if no match is found, the note remains empty.
