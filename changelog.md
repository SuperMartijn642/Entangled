### Entangled 1.4.1
- Fixed redstone signals from some other mods not working when Entangled is installed

### Entangled 1.4.0
- Entangled blocks now pass redstone signals to the bound block, can be disabled in the config
- Fixed chunks not being saved when unloading entangled blocks bound to each other
- Fixed Russian tooltips showing placeholders instead of values
- Fixed block and item names not being translated in German, Dutch, Korean, and Brazilian Portuguese
- Fixed placing bound entangled blocks on a server showing unknown dimension message
- Fixed possible crash when other mods access an entangled block right after it is loaded
- Fixed invalid blocks sometimes still being accessible through entangled blocks
- Fixed crash when the block inside an entangled block fails to render
- Fixed missing Korean and Brazilian Portuguese translations
- Fixed unknown dimension message not showing on servers
- Fixed incorrect Brazilian Portuguese messages when binding and unbinding entangled blocks
- Fixed missing Russian translation for the entangled block entry in Jade's config screen
- Fixed bound block highlight being offset when far from the world's origin

### Entangled 1.3.22
- Added French translations (thanks to programgames!)
- Updated mod icon
- Fixed Entangled blocks repeatedly loading the chunk of an unloaded target

### Entangled 1.3.21
- Added Japanese translations (thanks to Twister716!)
- Fixed cached block entity not being invalidated when received new entangled block data from server

### Entangled 1.3.20a
- Entangled block now automatically works for modded capabilities

### Entangled 1.3.20
- Fixed the WAILA/Jade/The One Probe showing air when the bound block is far away

### Entangled 1.3.19a
- Fixed entangled block querying capabilities from its dimension, rather than the bound block's dimension

### Entangled 1.3.19
- Added a config option to allow whitelisting blocks rather than blacklisting
- Added Russian translations (thanks to EnderDrag0n!)
- Added Turkish translations (thanks to RuyaSavascisi!)
- Updated Simplified Chinese translations (thanks to UraraChiya!)
- Fixed crash when breaking entangled blocks bound to each other

### Entangled 1.3.18
- Removed blacklist entries for Applied Energistics and Refined Storage blocks
- Fixed already bound entangled block items not being placeable

### Entangled 1.3.17
- Added a tag for invalid target blocks
- Added a tag blocks and block entities which should not be rendered
- Blocks from Applied Energistics and Refined Storage are now blacklisted by default to avoid buggy behaviour
- Improved Waila/Jade message coloring
- Fixed some ways to bypass the `maxDistance` and `allowDimensional` config options

### Entangled 1.3.16
- Initial release of Entangled for NeoForge
