# Changelog

All notable changes to Book UI CustomNPCs Dictionary will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1/), and this project adheres to
[Semantic Versioning](https://semver.org/spec/v2.0.0.html). Version-only suffixes (like `-1.21.1`) are the Minecraft
version on the jar file, not part of the semver version.

## [Unreleased]

### Documentation

- Standardized `README.md` and `CHANGELOG.md` to the workspace documentation format.

## [1.0.0] - 2026-12-20

### Added

- Initial release.
- In-game CustomNPCs bestiary page integrated into Book UI.
- Category view with icons, mob-card graph, customizable connection lines, drag-to-pan, and mouse-wheel zoom.
- Mob detail cards with 3D model preview, name/title, health, XP, drops, drop chances, and an **Info** tab.
- Per-player progression: mobs stay hidden until killed, and each drop unlocks only when it actually drops.
- Operator (OP) in-game tools to create/edit/delete categories, set visibility, backgrounds, line style, and arrange mob cards/links.
- Mob card editing tools (gear button) for card content and appearance.
- **Lost Page** item: OP (Creative) can bind it to a CustomNPCs NPC; any player can use **Shift + RMB** to unlock that mob and its configured drops (consumed on use).
- Server config (`config/bookuicustomnpcsdictionary-server.toml`) for selecting which saved CustomNPCs clone tabs are used.
