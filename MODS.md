# Mod list

The pack is a packwiz pack at the repository's root (`pack.toml`, `index.toml`, `mods/`, `config/`), with the companion
mod's source in `mod/`. So far it has the mods that dress its menus; the gameplay mods come with the next milestones
(DESIGN.md).

## Added

| Mod | Why |
|---|---|
| FancyMenu | Puts the pack's key art behind the title screen, the menus off it and the loading screens, and the pack's name and version on the title screen |
| Konkrete, Melody | Libraries FancyMenu needs |
| Drippy Loading Screen | FancyMenu's companion for the loading overlay; the overlay is listed as customizable, as in The Eternal Blade, but has no layout yet, so it's still Minecraft's own |

## Set in the pack's configs

| Mod | File | Setting |
|---|---|---|
| NeoForge loading screen | `config/fml/theme-default.json`, `theme-darkmode.json`, `adrift-loading.png` | The pack's key art as the background of the early loading screen, with the Mojang logo hidden so the art's title shows. The theme extends NeoForge's built-in one, so the progress bars and memory readout stay, and the dark-mode theme extends it in turn. The image must be a PNG |
| FancyMenu | `config/fancymenu/options.txt`, `customizablemenus.txt`, `customization/adrift_*.txt` | `show_welcome_screen = 'false'` skips the welcome window FancyMenu shows on the first launch, which is meant for pack makers. The title screen layout puts the key art (the loading screen's image) behind the menu and hides the Minecraft logo and splash text, so the art's own title shows; it also writes the pack's name and version in the top left corner, from `tools/set_version.py`. Three more put the same art behind the screens a world loads and closes through ("Preparing Resources...", "Saving world", "Loading terrain...", and the blank screen shown when leaving a server). Seven more put it, blurred and darkened as vanilla does its panorama, behind the menus off the title screen: the world list, Create New World, Edit World, the server list, Add Server, Direct Connection and the online-play warning. `customizablemenus.txt` turns customization on for each of these screens, which a layout needs. Every other screen shown with no world loaded (the options and their pages, the accessibility screen on the very first launch, the mod list) gets the same art from the companion mod (`client/MenuArt`, a scaled copy made by `tools/menu_art.py`), drawn where Minecraft would draw its panorama |

## Everything in the pack

- Drippy Loading Screen
- FancyMenu
- Konkrete
- Melody
