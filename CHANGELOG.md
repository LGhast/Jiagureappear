# Changelog

## 1.9.4

- Added a block outline for the Cangjie Jade Burin: blocks that can be turned into Jiagu inscriptions are highlighted with a green outline.
- Enhanced compatibility with the Elemenix mod by syncing the Classical Chinese (lzh) names of its new items.
- Corrected several Assembly recipes, removing conflicts caused by duplicate recipes.
- Fixed an issue where extra items placed during Assembly could still be treated as a valid recipe and consumed along with it.
- Fixed the Rubbing Machine producing invalid stack sizes when outputting multiple unstackable items.
- Fixed an issue where the Lei-Stones Amethyst Inscription's stone projectile appeared to come from behind the player's head. It now spawns in front of the player's view.
- Fixed an issue where legacy Jiagu inscriptions did not migrate correctly; old inscriptions are now retained.
- In multiplayer, configuration and Classical Chinese (lzh) names now follow the server, and local settings are restored after leaving the server.
- Fixed issues in some interfaces when items, entities, or enchantments lack Classical Chinese (lzh) names.
- Character values in the configuration now accept legacy decimal values, invalid entries are skipped, and characters added through configuration now appear reliably in the Dictionary, Creative tabs, and commands.
- Idiom descriptions can now be overridden or supplemented by resource packs, and the description cache refreshes after resources are reloaded.
- Optimized the Dictionary screen, including replacing the Lookup mode section buttons with checkboxes.
- Refactored tooltip handling, Dictionary widgets, and data lookup logic for better performance, stability, and maintainability.

## 1.9.3

- Fixed datapacks not applying custom characters, simplified-to-traditional mappings, idioms, Classical Chinese (lzh) names, or enchantment receiver mappings. Changes now take effect after `/reload`, clients stay in sync with the server in multiplayer, and invalid entries in data files are skipped with a log entry instead of affecting other content.
- Completed the Classical Chinese (lzh) translations for all config options.
- Characters added through config now appear in the Dictionary, JEI, item tooltips, and `/jiaguinfo`, and can be used in Assembly and Disassembly normally.
- The Dictionary now shows an Assembly layout for characters without a defined structure, instead of reporting that no recipe was found.
- Fixed the Wenchang Altar and Erudite Wenchang Altar still showing the old item, or even losing the displayed item, after it was removed or replaced.
- Fixed the Yaowang Gourd's Prescription screen losing, duplicating, or incorrectly processing Prescriptions when the block is broken, the screen closes unexpectedly, or the network lags.
- Fixed some common config options not taking effect on dedicated servers.
- Fixed a crash when opening a machine screen while its block entity is missing, such as when the block was replaced or is still loading.
- Fixed clickable areas from the previous Dictionary tab remaining active after switching tabs, which caused misclicks.
- Fixed the Rubbing Machine's template slot accepting items that cannot be rubbed, such as potions and enchanted books.
- Corrected redstone comparator output signal strengths for some blocks not matching their actual contents.
- Improved Dictionary lookup and idiom description loading speed, reducing stutter when opening the screen or switching tabs.
- Improved code structure for better readability and maintainability.

## 1.9.2

- Improved the rendering logic of the Wenchang Altar and Erudite Wenchang Altar.
- Improved the Yi-Conflagrant Amethyst Inscription: fixed Cremation preventing attacks from triggering, added a ring of fire to indicate the attack range, slightly slowed creatures within range, and made targets take more damage the closer they are to the edge of the range.
- Fixed the Japanese language file not taking effect.

## 1.9.1

- Added more Chinese characters, Classical Chinese (lzh) translations, and idiom collection content.

## 1.9.0

- Greatly expanded the Dictionary: it can now list all inscriptions, show idiom descriptions, distinguish collected and uncollected idioms, and in Lookup mode some characters can be clicked to jump to their pages.
- Added a Jiagu crafting screen, opened with R by default; Assembly and Disassembly no longer rely on a vanilla crafting table or the Character Disassembler.
- Reworked the idiom system: idioms are now registered via JSON and their descriptions are written in idiom files, instead of relying on configs or vanilla advancements.
- Added JEI integration for Assembly, Disassembly, Morphing, Rubbing, Enchantment Rubbing, and Prescribing recipes.
- Added interactive GUIs to the Auto Disassembler, Rubbing Machine, and Cangjie Morpher, replacing the old cumbersome interaction, and improved their compatibility with comparators and hoppers (such as Create's Chute).
- Reworked the core architecture: Jiagu inscriptions are now stored in data components instead of legacy NBT; improved the data components and tooltips of Jiagu characters, Taoist Talismans, and Prescriptions.
- Jiagu character textures and recipes no longer rely on many item models and recipe JSON files; their IDs, texture identifiers, and recipes are now registered via custom JSON.
- Added Creative tabs for all Prescriptions, Taoist Talismans, and base Jiagu characters for easier access and JEI lookup.
- Improved the use animation of Amethyst Inscriptions with custom animations.
- Improved the mod's commands and added useful commands for giving Jiagu characters in bulk and managing idiom collection.
- Added Japanese and French language files.
- Fixed some Amethyst Inscriptions unexpectedly sharing a single cooldown across the whole server in multiplayer.
- Fixed the Lei-Stones Amethyst Inscription's projectile sometimes triggering multiple explosions when hitting a block.
- Fixed random-number issues in the Scholar villager's random Jiagu character and Prescription trades and in Lucky Jiagu Blocks.

## 1.8.1

- Added the Traditional Chinese (zh_tw) language file.
- Added 35 Jiagu characters with unique textures.
- Added one collectible idiom.

## 1.8.0 *

- Removed the language restriction: the mod no longer requires the game language to be Classical Chinese (lzh) and works normally in any language setting.
- Added the Dictionary item, which lets players look up detailed information about any Chinese character (such as Assembly and Disassembly recipes and rubbable items), replacing the old keybind or command lookup.
- Improved the Yaowang Gourd: it can now be opened by right-clicking; players obtain the corresponding Prescription by assembling the Classical Chinese name of a status effect, without needing to have that effect themselves.
- Added a series of advancements that guide players through the mod's core gameplay.
- Reworked Taoist Talisman enchantment transfer: Talismans no longer use their own enchantments, but a new "Spell" data component.
- Greatly expanded configurability: many new config options let players customize the Classical Chinese names of items, blocks, entities, status effects, potions, and enchantments, support overriding existing mod content, and add names for content from other mods.
- This update mainly reworked existing content and added only four Jiagu characters with unique textures.

## 1.7.1

- Added 29 Jiagu characters with unique textures.
- Added dedicated prescription textures for Conduit Power, Weaving, Oozing, Infested, and Saturation.
- Added one collectible idiom advancement.

## 1.7.0

- Added 43 Jiagu characters with unique textures.
- Added one collectible idiom advancement.
- Added three Prescription storage slots to the Yi-Cure and Gu-Parasite Amethyst Inscriptions, opened with X; using the item now consumes stored Prescriptions directly without holding one.
- Adjusted the stone projectile damage of the Lei-Stones Amethyst Inscription and improved its explosion: it no longer harms the user, destroys drops, or breaks item frames.
- Added a quick-look keybind: press J while holding a Jiagu item to view its information without manually running the /jiaguinfo command.
- Greatly refactored the codebase to improve source readability and maintainability.

## 1.6.2

- Added 43 Jiagu characters with unique textures, continuing to expand the collectible character pool.
- Added two collectible idiom advancements.
- Improved and strengthened the values of the Panacea enchantment to make it more practical and effective in gameplay.
- Added copper-quality Jiagu characters to resolve recipe conflicts caused by the growing number of Jiagu characters.
- Fixed a bug in the /jiaguinfo command and expanded the feedback of the /jiagulack command.

## 1.6.1

- Added four prescription textures.

## 1.6.0

- Added 118 Jiagu characters with unique textures, greatly expanding the collection and exploration experience.
- Added a dedicated prescription texture for Blindness.
- Added two collectible idiom advancements.
- Fixed the Cangjie Ding-Tripod being unable to use enchanted-book enchantments when crafting Taoist Talismans.
- Improved Classical Chinese (lzh) translations for better compatibility with other mods, including correcting misused simplified characters.

## 1.5.0 *

- Added 56 Jiagu characters with unique textures.
- Added a dedicated prescription texture for Bad Omen.
- Added three collectible idiom advancements.
- Added the Scholar villager profession, which can trade Jiagu characters.
- Added the Zucchini (a reverse form of the pumpkin) and related food items.
- Greatly improved configurability: players can now customize prescription textures, Jiagu character textures, Jiagu character disassembly recipes, and other core content.
- Strengthened the values of the Yi-Cure and Gu-Parasite Amethyst Inscriptions to make them more practical.
- Added the Lei-Stones Amethyst Inscription: it launches rock items from the inventory as projectiles and deals area damage based on the rock's hardness.

## 1.4.0

- Added 23 Jiagu character textures and their recipes.
- Added dedicated prescription textures for Jump Boost, Slow Falling, Luck, and Unluck.
- Added five collectible idiom advancements.
- Fixed the Character Disassembler still showing success particles when disassembly failed.
- Fixed the Rubbing Table and Rubbing Machine consuming Jiagu characters incorrectly when an item's name contained multiple identical characters.

## 1.3.2 *

- Added many config options that let players customize various mod parameters.
- Added the diamond-tier Lucky Jiagu Block.

## 1.3.1

- Moved Bone Lamella and Turtle Plastron drops from overridden vanilla loot tables to loot modifiers, improving compatibility with other mods and datapacks.

## 1.3.0 *

- Added the Erudite Wenchang Altar, which can display up to four Jiagu characters at once.
- Introduced the idiom collection system: display four related Jiagu characters on the Erudite Wenchang Altar to form an idiom and unlock an advancement; the first release includes nine idiom advancements.
- Expanded Jiagu character textures: added unique textures for 38 characters, bringing the total to 565.
- Refactored the core code to improve stability.

## 1.2.1

- Fixed incorrect durability consumption when using the Yi-Conflagrant Amethyst Inscription.
- Fixed the Benevolence enchantment not scaling its effect with its level.
- The Yi-Conflagrant Amethyst Inscription now has a chance to deal double damage when attacking creatures with the jiagureappear:mobs_with_fur tag.
- Added prescription textures for Slowness and Wither.
- Added 11 Jiagu characters.

## 1.2.0 *

- Added 97 Jiagu characters with unique textures.
- Added the Yaowang Gourd and Empty Prescription: while playing in Classical Chinese (lzh), hold an Empty Prescription and right-click the gourd while under a status effect to receive the matching Prescription.
- Added the Parasite Spore and the Yi-Cure and Gu-Parasite Amethyst Inscriptions.
- Added four enchantments: Benevolence, Hippocrates, Malady, and Panacea.
- Added the Appetizing and Darkness potions, including their long, splash, lingering, and tipped variants.

## 1.1.0 *

- Added the Rubbing Machine and the Wenchang Altar, which can display a Jiagu character or other eligible item.
- Added 7 Jiagu characters with unique textures.

## 1.0.2 *

- Added the Auto Disassembler and Cangjie Morpher, which automate disassembly and character crafting.

## 1.0.1 *

- Initial release.
