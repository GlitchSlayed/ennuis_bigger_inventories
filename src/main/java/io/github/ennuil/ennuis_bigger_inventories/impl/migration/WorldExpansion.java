package io.github.ennuil.ennuis_bigger_inventories.impl.migration;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;

public final class WorldExpansion {
	public static final String EXPANDED = "ennuis_bigger_inventories:is_tenfoursized";
	public static final String MIGRATE_PLAYERS = "ennuis_bigger_inventories:migrate_vanilla_players";
	static final String RECEIPT = "ebi-vanilla-migration-v1";

	private WorldExpansion() {}

	/** Both entry points run while the caller owns the source LevelStorageAccess. */
	public static synchronized void expand(LevelStorageAccess access) throws IOException {
		update(access.getLevelPath(LevelResource.LEVEL_DATA_FILE), access);
	}

	public static synchronized Path copy(LevelStorageAccess access, String name) throws IOException {
		// Check the session lock and require a readable primary before copying any chunks.
		access.getUnfixedDataTag(false);
		return ServerWorldCopy.create(access.getLevelPath(LevelResource.ROOT), name,
			stage -> update(stage.resolve("level.dat"), null));
	}

	/** A null backup source is used exclusively for a private, unpublished, verified copy. */
	private static void update(Path file, LevelStorageAccess backupSource) throws IOException {
		if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Expected a regular level.dat");
		var original = read(file);
		var updated = original.copy();
		var data = updated.getCompound("Data").orElseThrow(() -> new IOException("Missing level.dat Data compound"));
		if (data.getIntOr("DataVersion", -1) != SharedConstants.getCurrentVersion().dataVersion().version()) {
			throw new IOException("Open and save a copy in vanilla 26.3 before expanding it");
		}
		boolean expanded = flag(data, EXPANDED);
		boolean migrate = flag(data, MIGRATE_PLAYERS);
		Path receipt = file.resolveSibling(RECEIPT);
		boolean recorded = hasReceipt(receipt);
		if (migrate && !expanded) throw new IOException("Inconsistent inventory migration metadata");
		if (expanded) {
			if (recorded && !migrate) throw new IOException("World metadata does not match its migration receipt");
			if (backupSource == null) PlayerSaveAudit.verify(file.getParent(), migrate ? 9 : 10);
			if (migrate && !recorded) record(receipt);
			return;
		}
		PlayerSaveAudit.verify(file.getParent(), 9);
		data.putBoolean(EXPANDED, true);
		data.putBoolean(MIGRATE_PLAYERS, true);
		// The original locked world is the rollback copy for a staged migration.
		if (backupSource != null && backupSource.makeWorldBackup() <= 0) throw new IOException("World backup was empty");
		var staged = Files.createTempFile(file.getParent(), "ebi-level-", ".tmp");
		try {
			NbtIo.writeCompressed(updated, staged);
			if (!updated.equals(read(staged))) throw new IOException("Could not verify staged level.dat");
			try (var channel = FileChannel.open(staged, StandardOpenOption.WRITE)) {
				channel.force(true);
			}
			if (!original.equals(read(file))) throw new IOException("World metadata changed during migration");
			// Publish the receipt first. A process interruption here blocks an ambiguous load.
			// An explicit in-place retry can finish the transaction under the same world lock.
			if (!recorded) record(receipt);
			try {
				Files.move(staged, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException failure) {
				// Roll back only our own receipt and only if the primary still matches the original.
				try {
					if (!recorded && original.equals(read(file))) Files.deleteIfExists(receipt);
				} catch (IOException | RuntimeException cleanup) {
					failure.addSuppressed(cleanup);
				}
				throw failure;
			}
		} finally {
			Files.deleteIfExists(staged);
		}
	}

	/** Also called on the fallback file, before vanilla can promote it over the primary. */
	public static void verifyRead(Path world, CompoundTag data) {
		try {
			boolean expanded = flag(data, EXPANDED);
			boolean migrate = flag(data, MIGRATE_PLAYERS);
			if ((migrate && !expanded) || (hasReceipt(world.resolve(RECEIPT)) && !(expanded && migrate))) {
				throw new IOException("Inventory layout disagrees with this world's conversion history");
			}
		} catch (IOException e) {
			// A vanilla NBT/IO error triggers fallback recovery. A layout conflict requires intervention.
			throw new IllegalStateException("Refusing to load ambiguous inventory metadata in " + world
				+ ". Restore a whole-world backup or explicitly complete an interrupted conversion.", e);
		}
	}

	public static void verifyMissingMetadata(Path world) {
		try {
			if (hasReceipt(world.resolve(RECEIPT))) throw new IOException("Converted world has no level.dat or level.dat_old");
		} catch (IOException e) {
			throw new IllegalStateException("Refusing to generate new metadata for " + world, e);
		}
	}

	private static boolean flag(CompoundTag data, String key) throws IOException {
		var tag = data.get(key);
		if (tag == null) return false;
		if (tag instanceof ByteTag value && (value.byteValue() == 0 || value.byteValue() == 1)) return value.byteValue() == 1;
		throw new IOException("Unrecognized inventory layout flag: " + key);
	}

	private static boolean hasReceipt(Path path) throws IOException {
		try {
			var attrs = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
			if (!attrs.isRegularFile() || attrs.size() != 0) throw new IOException("Invalid EBI migration receipt: " + path);
			return true;
		} catch (NoSuchFileException e) {
			return false;
		}
	}

	private static void record(Path receipt) throws IOException {
		try {
			Files.createFile(receipt);
		} catch (FileAlreadyExistsException e) {
			if (!hasReceipt(receipt)) throw e;
		}
	}

	private static CompoundTag read(Path path) throws IOException {
		return NbtIo.readCompressed(path, NbtAccounter.uncompressedQuota());
	}
}
