# Changelog

## [Unreleased]

## [0.4.1] - 2026-12-26

### Fixed
- **Solar Windmill standing still after loading**: approaching a windmill from far away could leave it stopped. It now starts as soon as its sails are loaded.
- **Solar Windmill stopping although the network had enough power**: next to other generators, the bearing only looked at its own capacity and considered itself overstressed.
- **Solar Windmill looking stopped after an autosave**: every save told the client the windmill had no capacity.
- **Solar generators counted twice after a reload** (seen on NeoForge 1.21.1): reloading a world by day added a vertical generator's capacity to its network a second time, until the network was rebuilt. In the same way, a reloaded solar windmill could count its machines' load twice.
- **Turning a horizontal generator with the wrench** now changes its output immediately instead of after up to 10 seconds.
- **Less server load**: generators turned by a faster source, or turned at night, no longer send an update every tick.
- **Shaft of a covered generator** now turns and is lit correctly when another source drives it.
- **Tools**: a pickaxe now speeds up breaking the advanced generators on Fabric, and pickaxe and axe both work on the Solar Windmill Bearing on all versions.
- **Fabric**: picking a coloured Solar Sail (middle mouse button) gives that colour instead of the white one, and the mod list shows the icon.
- **Description**: the generators provide 256 SU and 512 SU (16 SU per RPM), not 16 and 32.

### Internal
- **Short film set plays by itself**: the `Create Photomovement Short` world (`tools/showcase/make_short_world.py`) has a [FILM] button that plays all seven shots in one take (about 2.5 minutes), with black screens before and after. The camera is an invisible entity, so the mouse can't shift the picture, and three shots glide. New shot: an east- and a west-facing horizontal generator through a whole day, their stress gauges following the sun. The advanced shot now shows both generators over their cogwheels.
- **Cutting the Short**: `tools/showcase/cut_short.py` turns a recording of the [FILM] run into the finished 1080x1920 Short with captions. It finds the film's start by the black screen, so no cut points have to be set by hand. Needs ffmpeg.
- **Repository tidy-up**: one changelog (this file; the 0.1.2 entry was missing here and is now included) and one bug list (`docs/bugs.md`). `mic/` is now `media/`. New architecture documentation after arc42 in `docs/architecture/`, an index in `docs/README.md` and a guide to the scripts in `tools/README.md`. `docs/Current-Dev-Status.md` shows the current targets and version again. `tools/build_mod.sh` no longer tries to build the removed Forge target. The CI no longer writes into the repository's `gradle.properties`.
- **Shared resources**: the 300 resource files that were byte-for-byte the same on all three targets (all blockstates, most models and textures, the German and Spanish translations, most Ponder schematics) now exist once, in `common/src/main/resources`, instead of three times. The jars contain the same files as before. A new headless test (`CommonResourcesTest`) fails if a file exists both in `common/` and in a target.
- **New tests**: every fix above that can be checked without a screen has a test on all three targets. `tools/showcase/make_check_worlds.py` builds two worlds for the rest.

### Supported Platforms
- NeoForge 1.21.1
- NeoForge 1.20.1 (also works on Forge 1.20.1)
- Fabric 1.20.1

---

## [0.4.0] - 2026-11-14

### New look
- **Solar Sails**: the sail face is now a real solar panel -- four dark blue cells divided by silver busbars, with a highlight across the cells -- instead of Create's plain canvas with a few red pixels. The dye colour still shows as a thin stitched border around each panel, so coloured windmills keep their colour. All 16 colours.
- **Solar Windmill Bearing**: no longer a copy of Create's windmill bearing with a red outline. Each side now has an inset solar panel in a brass frame, matching the sails, and the red outline is a brass trim. The item in your hand and inventory shows the same look. Create's green rotating top is unchanged.
- **Advanced Solar Generator**: the two shaft sides showed Create's andesite gearbox inside the brass casing. They now use the brass gearbox texture, like Create's Sequenced Gearshift. Vertical and horizontal, all colours.

### Fixed
- **Regular sails next to Solar Sails now count**: mixing Create's sails with Solar Sails on one windmill used to waste the regular sails -- e.g. 8 solar + 4 regular gave the same power as the 8 solar sails alone, and 4 + 4 gave nothing. They now add up, so 4 solar + 4 regular give 768 SU. Windmills with only one kind of sail are unchanged.
- **Placement preview for regular sails**: holding a Create sail and pointing at a Solar Sail now shows the ghost block, so a solar windmill can be extended with regular sails.

### Internal
- New tests: every texture a model uses must exist, and mixed windmills are checked in-game on all three targets.

### Supported Platforms
- NeoForge 1.21.1
- NeoForge 1.20.1 (also works on Forge 1.20.1)
- Fabric 1.20.1

---

## [0.3.4] - 2026-08-20

### Fixed
- **Solar Sails and the Solar Windmill Bearing dropped nothing on 1.20.1**: breaking a Solar Sail (any colour) or a Solar Windmill Bearing on Fabric 1.20.1 or NeoForge/Forge 1.20.1 destroyed the block without dropping its item, and Silk Touch made no difference. The 17 loot tables involved had only ever been written for 1.21.1. A block with no loot table drops nothing at all, and Silk Touch is a branch *inside* a loot table -- with no table there was nothing for it to trigger. NeoForge 1.21.1 was never affected. Reported on CurseForge.
- **Mineable tags never applied on 1.20.1**: both 1.20.1 targets shipped their `mineable/axe` and `mineable/pickaxe` tags under `data/minecraft/tags/block/`, which is the folder name 1.20.5 introduced. 1.20.1 reads `tags/blocks/`, so it never saw the files and the solar generators got no tool speed bonus. Drops were not affected by this -- no block in the mod requires a specific tool to drop.

### Internal
- **Shared source set**: the block entities, renderers and server config that were copy-pasted across all three targets now live once under `common/` and are compiled into each target against its own Minecraft version.
- **Tests**: headless unit and resource tests (`gradlew :common:test`) and 36 in-game tests on NeoForge 1.21.1 (`gradlew :neoforge:1211:runGameTestServer`). Two of the resource tests exist because of the two bugs above: one asserts that every block has a loot table, the other that each target's data folders use the naming of its Minecraft version.
- **CI**: builds and tests all three targets on every push.
- **Build script**: `tools/build_mod.ps1` invoked a `gradlew.bat` inside each target folder. No such file exists -- there is one wrapper, at the repository root -- so the script aborted on the first target. It now runs `:neoforge:1201:build` and friends from the root, which is also the only way the shared `common/` sources resolve. The headless tests run first; `-SkipTests` opts out.
- **Version bump script**: `tools/bump_version.ps1` wrote `gradle.properties` with a UTF-8 BOM in front of the first line.

### Supported Platforms
- NeoForge 1.21.1
- NeoForge 1.20.1
- Fabric 1.20.1

---

## [0.3.3] - 2026-05-12

### Fixed
- **Modded dye crash**: Fixed [#13](https://github.com/nedzad-winter/CreatePhotomovement/issues/13) — using a modded dye (e.g. from *Dye Depot*, *El and L's Dye mod*, *Delicate Dyes*) on solar generators or solar sails would crash the game and corrupt the world. The dye → block lookup now safely ignores colors the mod doesn't have variants for, so right-clicking with a modded dye is a no-op instead of a crash. Affected blocks: Solar Generator and Advanced Solar Generator (vertical and horizontal variants), and Solar Sails.

### Internal
- **Version bump tool**: Added `tools/bump_version.ps1` to update `mod_version` across the root and all three per-loader `gradle.properties` files in one go.

### Supported Platforms
- NeoForge 1.21.1
- NeoForge 1.20.1
- Fabric 1.20.1

---

## [0.3.2] - 2026-05-09

### Fixed
- **Solar Windmill Bearing**: Fixed [#11](https://github.com/nedzad-winter/CreatePhotomovement/issues/11) — multiple visual issues with the bearing block:
    - Bearing top and back-shaft were invisible while Flywheel was active (Flywheel default). Registered Create's `BearingVisual` as the Flywheel visualization for `SOLAR_WINDMILL_BEARING`, mirroring Create's own `WindmillBearingBlockEntity` setup.
    - Bearing top showed a static "ghost" while the contraption rotated. Removed the static `Top` cuboid from `solar_windmill_bearing.json` — that Y 12-16 slot is reserved for the dynamic partial model.
    - Bearing top and shaft rendered nearly black even with open sky overhead. Added `.noOcclusion()` and overrode `propagatesSkylightDown` / `getLightBlock` on `SolarWindmillBearingBlock` so sky light reaches the bearing's position.

### Removed
- **Forge 1.20.1**: Removed the empty `forge/` build target. NeoForge 1.20.1 is a near-drop-in fork of Forge 1.20.1, so users on Forge can use the NeoForge 1.20.1 jar.

### Internal
- **Publish script**: Fixed `tools/publish_mod.ps1` so Modrinth uploads use the same per-loader naming as CurseForge (`createphotomovement-{loader}-{mc}-{version}`). The previous script sent the same `version_number` (`0.3.2`) for all three jars, which Modrinth rejects as a duplicate after the first upload — this is why only 2 of 3 jars made it onto Modrinth for v0.3.1.

### Supported Platforms
- NeoForge 1.21.1
- NeoForge 1.20.1
- Fabric 1.20.1

---

## [0.3.1] - 2026-02-16

### Added
- **Ponder**:
    - Created new Ponder scenes for Horizontal Solar Generator
    - Created new Ponder scenes for Solar Generator
    - Created new Ponder scenes for Solar Sails

### Fixed
- **Ponder**:
    - Fixed Ponder scene block pointing for obstructions

### General
- Mod version bumped to 0.3.1

## [0.3.0] - 2026-02-09

### Added
- **Solar Windmill Bearing & Sails**: New windmill bearing and sail components for generating rotational power from wind
- **16 color variants**: 16 colors for Solar Sails
- **Conversion recipes**: Convert between vertical and horizontal advanced generators (preserving color)
- **Dyeing recipes**: Dye any advanced generator to any of the 16 colors
- **In-world dyeing**: Right-click with dye to change color without crafting

### Changed
- All generator types now use item tags for dyeing recipes (allows re-dyeing colored blocks)
- Improved recipe organization with consistent naming conventions


### Supported Platforms
- NeoForge 1.21.1
- (Neo)Forge 1.20.1


## [0.3.0] - 2026-02-01

### Fixed
- **Solar Generator Visuals**: Raised glass layer on all solar generators (basic and advanced, vertical and horizontal) by 1 pixel to sit flush with the top of the block

---

## [0.2.0] - 2026-01-18

### Added
- **Advanced Solar Generator**: New brass-casing solar generator with 2x power output
- **Horizontal Advanced Solar Generator**: Horizontal variant of the advanced solar generator
- **34 new color variants**: 16 colors for Advanced and 16 for Horizontal Advanced generators
- **Conversion recipes**: Convert between vertical and horizontal advanced generators (preserving color)
- **Dyeing recipes**: Dye any advanced generator to any of the 16 colors
- **In-world dyeing**: Right-click with dye to change color without crafting

### Changed
- All generator types now use item tags for dyeing recipes (allows re-dyeing colored blocks)
- Improved recipe organization with consistent naming conventions

### Technical
- Added `adv_solar_generators` and `horz_adv_solar_generators` item/block tags
- All mod versions updated to 0.2.0

### Supported Platforms
- NeoForge 1.21.1
- NeoForge 1.20.1
- Forge 1.20.1
- Fabric 1.20.1

---

## [0.1.3] - 2026-01-16

### Added
- **Fabric 1.20.1 Support**: Officially ported mod to Fabric 1.20.1 (migrated to MojMap)
- Spanish (es_es) translation (Community contribution: albertosaurio65)

### Fixed
- **Solar Generator Logic**:
  - Fixed sky access detection to correctly check for obstructions at any height
  - Fixed generator not starting immediately upon placement
- **Visuals**:
  - Fixed transparency rendering for colored Solar Generators (stained glass)
- **Recipes**:
  - Fixed JEI display issues for Solar Generator recipes (Fabric)

## [0.1.2] - 2026-01-15

### Fixed
- Fixed rain detection - generators now produce half speed (8 RPM) when raining

### Changed
- Updated light level text from "higher than 12" to "12 or higher"

## [0.1.1] - 2026-01-12

### Fixed
- Fixed recipe loading on Forge and NeoForge 1.20.1
  - Changed recipe result format from `"id"` to `"item"` (1.20.1 format)
  - Renamed `recipe/` directory to `recipes/` to match Minecraft's data pack structure
- Added missing MixinExtras dependency for Forge 1.20.1

### Notes
- This release adds support for Forge 1.20.1 and NeoForge 1.20.1
- All crafting recipes (Solar Generator, Horizontal Solar Generator, and all color variants) now load correctly

## [0.1.0] - 2026-01-09

### Added
- Initial release
- Solar Generator block - generates rotational power from sunlight
- Horizontal Solar Generator variant
- 16 color variants for both generator types
- Ponder scenes for tutorials
- JEI integration
