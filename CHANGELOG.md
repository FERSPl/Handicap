## v1.10 Changelog

### *What's new?*
- **Easy mode**
  - New game rule, off by default: Blind, Inverted Vision, Derealization, Double Vision, Visual Agnosia, Myopia, Hyperopia, Tunnel Vision, Spatial Disorientation and Parkinson's now come in 30-second episodes, with breaks of 1 to 2 minutes.
  - All of a player's episodes start and stop together, with a message each time.
  - Turn it on in the "Game rules" tab of the settings menu, or with `/handicap settings easy <true|false>`.
- **Disable handicaps with commands**
  - `/handicap settings disable <handicap|all>` turns a handicap off for the world: players who have it lose it, and nobody can get it anymore.
  - `/handicap settings enable <handicap|all>` turns it back on.
  - `/handicap settings disabled` lists the disabled handicaps.
  - These commands change the same list as the "Disabled handicaps" screen of the settings menu.

### *Changes & Balancing*
- **Stacking**
  - The Max setting is now part of Stacking: Off, On with a limit from 2 to 20, or On without limit (∞). Your worlds keep their current settings.
  - `/handicap settings stacking <off|on|number>` replaces `/handicap settings max`, which is removed. `true` and `false` still work.
- **Settings menu**
  - Stacking, Timer, Duration and HUD scale are now sliders.
- **Short**
  - No longer takes away half of your hearts.
- **Lactose Intolerance**
  - New description: "You are allergic to milk".
- **Celiac Disease**
  - New description: "You are allergic to bread and cookies".
- **Tunnel Vision**
  - Your field of view is now wider.
- **Paraplegia**
  - The "You need a wheelchair" message now shows with Paraplegia alone, not only together with Amputated Leg.
- **Action bar**
  - Migraine, Vertigo, Sleepwalking and Kleptomania messages no longer cover other messages, like "Life gave you".

### *Fixes*
- **26.4**
  - The inventory panel can scroll again when you have more than 15 handicaps.
  - The cast on the arm shows again in first person.
  - Works on Minecraft 26.4.1 too (NeoForge 26.4.1.x for 26.4.1).
- **1.20.1**
  - Short now also reduces your attack reach, like in the other versions.

### *Other*
- No more limit of 128 handicaps, for addons that add their own. Thanks to Heaper!
- NeoForge 26.4 updated to 26.4.0.34-beta.
