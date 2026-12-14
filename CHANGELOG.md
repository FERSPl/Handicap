## v1.9 Changelog

### *What's new?*
- **Keep on death**
  - New game rule: **Keep on death**, in the Game rules tab of the settings menu or with `/handicap settings death true|false`.
  - With sync on, one player's death removes everyone's handicaps, and the others are told.
- **Screen filters now stack**
  - Visual handicaps like `color_blind`, `tunnel_vision`, `double_vision` or `inverted_vision` now all show at the same time, in every version.
  - Before, you could only get one screen filter handicap at a time.
- **Servers without the mod**
  - If you join a server that doesn't have Handicap installed, a message tells you once that handicaps can't be given there.
  - The settings menu and the inventory panel also show it: the game rules are locked, with a note to install the mod on the server.

### *For developers*
- **Timer**
  - New `HandicapState.addTimerTicks(int)`: other mods and plugins can add or remove time on the handicap timer.
