# Ennui's Bigger Inventories

Ennui's Bigger Inventories is an inventory overhaul mod that does such in a way that fits vanilla Minecraft naturally: it adds a tenth column not only to the player inventory but also to chests, barrels, shulker boxes, and everything!

See more on the [Modrinth page](https://modrinth.com/mod/ennuis_bigger_inventories)!

## Download

This mod is available for download on:

- [Modrinth (recommended)](https://modrinth.com/mod/ennuis_bigger_inventories)
- [CurseForge](https://www.curseforge.com/minecraft/mc-mods/ennuis-bigger-inventories)
- [GitHub Releases](https://github.com/EnnuiL/ennuis_bigger_inventories/releases)

## Migrate a 26.3 dedicated server

Install EBI 0.5.0-beta.2+26.3 and its required Fabric API on the server and clients. The expanded server checks client layout support during connection configuration, before creating the player inventory. Update earlier EBI clients before connecting to an expanded server.

**Copy an existing server world.** Stop the server cleanly and run the following from the normal server working directory. Use the same Java 25 installation, Fabric launcher, and JVM arguments as your normal startup command. Replace `world` with the current `level-name` and `world-ebi` with an unused sibling folder name. Keep any existing `--universe` argument.

```sh
java -jar fabric-server-launch.jar --world world --copyExpandedWorld world-ebi nogui
```

The command takes the source's Minecraft session lock, copies the complete world to a staging directory, and compares each regular file byte-for-byte. This includes dimensions, region and entity files, player data, datapacks, and mod-specific files inside the world. It skips the source session lock. Links and special files stop the copy and identify the affected entry. Keep mods, server configuration, and any externally stored mod data with your test server.

The converter checks saved player slot numbers, including offline player records and their fallbacks. For older player records it runs Minecraft's player data fixer in memory. Duplicate slots, slots outside the recorded layout, unreadable records, and unsupported column markers stop migration. A current 26.3 world can contain older player files. Upgrade older vanilla worlds on a separate copy in vanilla 26.3 first. Upgrade modded worlds with their compatible mod set, then save and stop them.

On success the converter publishes the completed world under the requested name, logs its path, and exits before starting gameplay. Remove `--copyExpandedWorld`, set `level-name=world-ebi` in `server.properties` (and update any `--world` override), and start normally. Check a populated inventory, ender chest and container, save, restart, and check them again before inviting players. To roll back, stop the server and select the original world. Progress made in the copy stays in the copy.

The destination must be new, with enough free space for a full copy. An interrupted process may leave a sibling named `.ebi-copy-<destination>.pending`. Keep it aside while diagnosing the interruption and rerun with a fresh destination name. A pending directory is an incomplete copy.

**In-place conversion.** If a separate live world folder is impractical, start once with `--world world --expandAllInventories`. The converter finishes a full Minecraft backup before atomically replacing the primary metadata. Remove the option on later starts. To roll back, stop the server and restore the entire pre-expansion backup to an empty world directory.

## Migrate a single-player world

Select the world, choose **Edit → Expand All Inventories**, and confirm. This uses the same preflight, full backup, and verified metadata replacement as the in-place server path.

## Inventory layout and recovery

Vanilla players retain each inventory and ender-chest row. The new tenth column starts empty. On first login the mod moves the stacks in memory, and the next normal player save records the new layout alongside the items. Equipment, selected hotbar slot, components, and offline player files retain their data. Placed storage, chest vehicles, and shulker-box items retain their saved slot numbers and wrap across ten columns. Existing expanded EBI worlds retain their layout.

Converted worlds carry an empty `ebi-vanilla-migration-v1` receipt next to `level.dat`. Keep it with world backups. If vanilla tries to restore nine-column metadata over a converted world, EBI stops the load. Restore a matched whole-world backup. If conversion itself was interrupted between recording the receipt and replacing metadata, the explicit in-place command can finish the transaction under the world lock. Keep EBI installed while the expanded slots are in use. Vanilla can discard items stored in those slots when it saves.

Other mods can supply storage in separate components or menus. Mods that change the same player inventory slot count or the stock shulker menu can conflict. EBI checks their actual capacities before using its ten-column layout. Test the exact client and server modpack on the copy.

## Fabricated Apotheosis 26.3

Apothic and Raven enchanting tables, the gem case and cutting table, and the augmenting, reforging, and salvaging menus keep their nine-column artwork. In expanded worlds they show columns one through nine of each player row. Column ten remains accessible in the normal player inventory. The workstation slot numbers stay stable for shift-click and JEI recipe transfer. Both sides of a multiplayer connection should run the same EBI build.
