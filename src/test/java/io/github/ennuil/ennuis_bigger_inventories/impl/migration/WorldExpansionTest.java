package io.github.ennuil.ennuis_bigger_inventories.impl.migration;

import io.github.ennuil.ennuis_bigger_inventories.impl.compat.ApotheosisMenuTest;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Comparator;
import java.util.zip.ZipFile;

public final class WorldExpansionTest {
	public static void main(String[] args) throws Exception {
		ApotheosisMenuTest.main(args);
		VanillaRowsTest.main(args);
		ServerWorldCopyTest.main(args);
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		verifySlotAudit();
		var root = Files.createTempDirectory("ebi-migration-test");
		try {
			var source = LevelStorageSource.createDefault(root.resolve("saves"));
			try (var access = source.validateAndCreateAccess("fixture")) {
				var file = access.getLevelPath(LevelResource.LEVEL_DATA_FILE);
				var old = access.getLevelPath(LevelResource.OLD_LEVEL_DATA_FILE);
				var original = new CompoundTag();
				original.putString("unknown-root-key", "keep");
				var data = new CompoundTag();
				data.putInt("DataVersion", SharedConstants.getCurrentVersion().dataVersion().version());
				data.putIntArray("singleplayer_uuid", new int[]{4, 8, 15, 16});
				var extension = new CompoundTag();
				extension.putString("owner", "other mod");
				data.put("unknown-extension", extension);
				original.put("Data", data);
				NbtIo.writeCompressed(original, file);
				var bytes = Files.readAllBytes(file);
				Files.write(old, bytes);
				var playerPath = "players/data/00000000-0000-0000-0000-000000000001.dat";
				var playerFile = file.getParent().resolve(playerPath);
				Files.createDirectories(playerFile.getParent());
				var player = new CompoundTag();
				player.putInt("DataVersion", SharedConstants.getCurrentVersion().dataVersion().version());
				var inventory = new ListTag();
				var stack = new CompoundTag();
				stack.putByte("Slot", (byte) 35);
				stack.putString("id", "minecraft:diamond");
				inventory.add(stack);
				player.put("Inventory", inventory);
				NbtIo.writeCompressed(player, playerFile);
				var playerBytes = Files.readAllBytes(playerFile);
				var badBackup = playerFile.resolveSibling(playerFile.getFileName() + "_old");
				Files.writeString(badBackup, "bad player backup");
				try {
					WorldExpansion.copy(access, "copy");
					throw new AssertionError("Published a world with a damaged player fallback");
				} catch (IOException expectedFailure) {
					check(!Files.exists(file.getParent().resolveSibling("copy")), "published rejected copy");
					check(Arrays.equals(bytes, Files.readAllBytes(file)), "audit changed source");
				}
				Files.delete(badBackup);
				var copy = WorldExpansion.copy(access, "copy");
				check(Arrays.equals(bytes, Files.readAllBytes(file)), "copy modified source");
				check(Arrays.equals(playerBytes, Files.readAllBytes(copy.resolve(playerPath))), "copy rewrote player data");
				check(Files.exists(copy.resolve(WorldExpansion.RECEIPT)), "missing copy receipt");
				WorldExpansion.verifyRead(copy, NbtIo.readCompressed(copy.resolve("level.dat"), NbtAccounter.uncompressedQuota()).getCompound("Data").orElseThrow());
				try {
					WorldExpansion.verifyRead(copy, data);
					throw new AssertionError("Accepted vanilla fallback for expanded copy");
				} catch (IllegalStateException expectedFailure) {
					// Vanilla must not restore the older layout.
				}
				try {
					WorldExpansion.verifyMissingMetadata(copy);
					throw new AssertionError("Accepted regeneration of missing metadata");
				} catch (IllegalStateException expectedFailure) {
					// A converted world must never be mistaken for a new world.
				}

				// Make the backup path unwritable even when tests have elevated filesystem permissions.
				Files.writeString(source.getBackupPath(), "this is a file");
				try {
					WorldExpansion.expand(access);
					throw new AssertionError("Migration continued after a backup failure");
				} catch (IOException | RuntimeException expected) {
					check(Arrays.equals(bytes, Files.readAllBytes(file)), "primary changed after failed backup");
				}
				Files.delete(source.getBackupPath());
				WorldExpansion.expand(access);
				var expected = original.copy();
				var updated = expected.getCompound("Data").orElseThrow();
				updated.putBoolean(WorldExpansion.EXPANDED, true);
				updated.putBoolean(WorldExpansion.MIGRATE_PLAYERS, true);
				check(expected.equals(NbtIo.readCompressed(file, NbtAccounter.uncompressedQuota())), "metadata changed");
				check(Arrays.equals(bytes, Files.readAllBytes(old)), "fallback changed");
				check(Arrays.equals(playerBytes, Files.readAllBytes(playerFile)), "offline player file changed");
				var committed = Files.readAllBytes(file);
				WorldExpansion.expand(access);
				check(Arrays.equals(committed, Files.readAllBytes(file)), "already-expanded world rewritten");
				try (var backups = Files.list(source.getBackupPath())) {
					var files = backups.toList();
					check(files.size() == 1, "unexpected backup count");
					try (var zip = new ZipFile(files.getFirst().toFile())) {
						for (var name : new String[]{"fixture/level.dat", "fixture/level.dat_old", "fixture/" + playerPath}) {
							try (var input = zip.getInputStream(zip.getEntry(name))) {
								check(Arrays.equals(name.endsWith(playerPath) ? playerBytes : bytes, input.readAllBytes()), "backup mismatch for " + name);
							}
						}
					}
				}
				data.putString(WorldExpansion.EXPANDED, "broken");
				NbtIo.writeCompressed(original, file);
				var malformed = Files.readAllBytes(file);
				try {
					WorldExpansion.expand(access);
					throw new AssertionError("Invalid layout flag accepted");
				} catch (IOException expectedFailure) {
					check(Arrays.equals(malformed, Files.readAllBytes(file)), "malformed input changed");
				}
			}
		} finally {
			try (var paths = Files.walk(root)) {
				for (var path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
			}
		}
	}

	private static void verifySlotAudit() throws IOException {
		var player = new CompoundTag();
		var list = new ListTag();
		player.put("EnderItems", list);
		var first = new CompoundTag();
		list.add(first); // Slot defaults to zero.
		PlayerSaveAudit.verifyPlayer(player, 9);
		var second = new CompoundTag();
		list.add(second);
		for (int invalid : new int[]{0, -1, 27, 256}) {
			second.putInt("Slot", invalid);
			try {
				PlayerSaveAudit.verifyPlayer(player, 9);
				throw new AssertionError("Accepted duplicate or foreign ender slot " + invalid);
			} catch (IOException expected) {
				// No game entity or item registry is needed to detect this loss.
			}
		}
		second.putByte("Slot", (byte) 29);
		PlayerSaveAudit.verifyPlayer(player, 10); // Older EBI worlds had no per-player marker.
		player.putInt(PlayerSaveAudit.COLUMNS, 10);
		PlayerSaveAudit.verifyPlayer(player, 9);
		player.putString(PlayerSaveAudit.COLUMNS, "unknown");
		try {
			PlayerSaveAudit.verifyPlayer(player, 9);
			throw new AssertionError("Accepted unknown player layout");
		} catch (IOException expected) {
			// Unknown schemas must not be marked as migrated.
		}
	}

	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
	}
}
