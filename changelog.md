### Entangled 1.4.1
- Fixed redstone signals from some other mods not working when Entangled is installed

### Entangled 1.4.0
- Entangled blocks now pass redstone signals to the bound block, can be disabled in the config
- Fixed items getting lost or duplicated when the bound block's chunk is unloaded
- Fixed Hwyla and The One Probe not showing modded dimensions correctly for entangled blocks
- Fixed Russian tooltips showing placeholders instead of values
- Fixed block and item names not being translated in German, Dutch, Korean, and Brazilian Portuguese
- Fixed possible crash when other mods access an entangled block right after it is loaded
- Fixed invalid blocks sometimes still being accessible through entangled blocks
- Fixed crash when the block inside an entangled block fails to render
- Fixed missing Korean and Brazilian Portuguese translations
- Fixed incorrect Brazilian Portuguese messages when binding and unbinding entangled blocks

### Entangled 1.3.22
- Added French translations (thanks to programgames!)
- Updated mod icon

### Entangled 1.3.21
- Added Japanese translations (thanks to Twister716!)
- Fixed cached block entity not being invalidated when received new entangled block data from server

### Entangled 1.3.20
- Fixed the WAILA/Jade/The One Probe showing air when the bound block is far away

### Entangled 1.3.19
- Added a config option to allow whitelisting blocks rather than blacklisting
- Added Russian translations (thanks to EnderDrag0n!)
- Added Turkish translations (thanks to RuyaSavascisi!)
- Updated Simplified Chinese translations (thanks to UraraChiya!)
- Fixed crash when generating tooltip for entangled binder bound to a custom dimension
- Fixed The One Probe integration showing translation keys when on a dedicated server

### Entangled 1.3.18a
- Fixed crash when generating tooltip for entangled binder bound to a custom dimension

### Entangled 1.3.18
- Removed blacklist entries for Applied Energistics and Refined Storage blocks
- Networking capabilities from Refined Storage will no longer be passed on by entangled blocks
- Fixed already bound entangled block items not being placeable
- Fixed crash when generating tooltip for entangled blocks bound to a custom dimension
- Fixed entangled binder's selected block not actually clearing when it says so

### Entangled 1.3.17
- Added a tag for invalid target blocks
- Added a tag blocks and block entities which should not be rendered
- Blocks from Applied Energistics and Refined Storage are now blacklisted by default to avoid buggy behaviour
- Improved Waila/Jade message coloring
- Fixed some ways to bypass the `maxDistance` and `allowDimensional` config options
- Fixed some cases where the incorrect dimension id was checked

### Entangled 1.3.16a
- Fixed bound block names in Waila and The One Probe tips
- Fixed selected block highlight offset when far away from spawn

### Entangled 1.3.16
- Fixed some blocks not visually connecting to the entangled block

### Entangled 1.3.15
- Errors from rendering blocks inside entangled blocks will now be reported instead of crashing the game

### Entangled 1.3.14
- Fixed pipes sometimes disconnecting

### Entangled 1.3.13a
- Fixed crash when saving entangled block data

### Entangled 1.3.13
- Updated Brazilian Portuguese translations (thanks to FITFC!)

### Entangled 1.3.12
- Updated to core library 1.1
- Fix rare server crash when the area of the bound block is unloaded
