package io.github.ennuil.ennuis_bigger_inventories.impl.migration;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.NumericTag;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.UUID;

public final class PlayerSaveAudit {
	public static final String COLUMNS = "ennuis_bigger_inventories:player_columns";

	private PlayerSaveAudit() {}

	static void verify(Path world, int unmarkedColumns) throws IOException {
		Path dir = world.resolve(LevelResource.PLAYER_DATA_DIR.id());
		try {
			if (!Files.readAttributes(dir, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS).isDirectory()) {
				throw new IOException("Expected a regular player data directory: " + dir);
			}
		} catch (NoSuchFileException e) {
			return; // A new world can have no player records yet.
		}
		try (var files = Files.newDirectoryStream(dir)) {
			for (var file : files) {
				String name = file.getFileName().toString();
				if (!isPlayerFile(name)) continue;
				try {
					if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Expected a regular file");
					var player = NbtIo.readCompressed(file, NbtAccounter.uncompressedQuota());
					int version = NbtUtils.getDataVersion(player);
					int current = SharedConstants.getCurrentVersion().dataVersion().version();
					if (version > current) throw new IOException("Player record is from a newer game version");
					if (version < current) {
						// Mirror vanilla's player loader without writing the upgraded record to disk.
						player = DataFixTypes.PLAYER.updateToCurrentVersion(DataFixers.getDataFixer(), player, version);
					}
					verifyPlayer(player, unmarkedColumns);
				} catch (RuntimeException | IOException e) {
					throw new IOException("Cannot safely migrate " + file + ": " + e.getMessage(), e);
				}
			}
		}
	}

	private static boolean isPlayerFile(String name) {
		int dot = name.indexOf('.');
		if (dot < 0) return false;
		String suffix = name.substring(dot);
		if (!suffix.equals(".dat") && !suffix.equals(".dat_old")) return false;
		String uuid = name.substring(0, dot);
		try {
			return UUID.fromString(uuid).toString().equalsIgnoreCase(uuid);
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	static void verifyPlayer(CompoundTag player, int unmarkedColumns) throws IOException {
		var layout = player.get(COLUMNS);
		int columns = unmarkedColumns;
		if (layout != null) {
			if (!(layout instanceof IntTag value) || (value.intValue() != 9 && value.intValue() != 10)) {
				throw new IOException("Unrecognized player column count");
			}
			columns = value.intValue();
		}
		verifySlots(player, "Inventory", columns * 4);
		verifySlots(player, "EnderItems", columns * 3);
	}

	private static void verifySlots(CompoundTag player, String key, int capacity) throws IOException {
		if (!player.contains(key)) return;
		var items = player.getList(key).orElseThrow(() -> new IOException(key + " is not an item list"));
		var occupied = new boolean[capacity];
		for (var entry : items) {
			if (!(entry instanceof CompoundTag item)) throw new IOException("Invalid entry in " + key);
			var raw = item.get("Slot");
			// ItemStackWithSlot.CODEC defaults a missing Slot to zero.
			int slot = raw == null ? 0 : ExtraCodecs.UNSIGNED_BYTE.parse(NbtOps.INSTANCE, raw)
				.result().orElseThrow(() -> new IOException("Invalid slot tag in " + key));
			if (raw != null && (!(raw instanceof NumericTag number) || number.doubleValue() != slot)) {
				throw new IOException("Lossy slot number in " + key);
			}
			if (slot < 0 || slot >= capacity) throw new IOException(key + " contains foreign slot " + slot);
			if (occupied[slot]) throw new IOException(key + " contains two stacks at slot " + slot);
			occupied[slot] = true;
		}
	}
}
