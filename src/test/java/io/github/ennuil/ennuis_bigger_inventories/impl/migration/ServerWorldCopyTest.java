package io.github.ennuil.ennuis_bigger_inventories.impl.migration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;

public final class ServerWorldCopyTest {
	public static void main(String[] args) throws Exception {
		var parent = Files.createTempDirectory("ebi-copy-test");
		try {
			var source = Files.createDirectory(parent.resolve("world"));
			var chunks = Path.of("dimensions/minecraft/overworld/region/r.0.0.mca");
			var account = Path.of("players/data/00000000-0000-0000-0000-000000000001.dat");
			var region = new byte[4096 * 3];
			Arrays.fill(region, (byte) 19);
			Files.createDirectories(source.resolve(chunks).getParent());
			Files.createDirectories(source.resolve(account).getParent());
			Files.write(source.resolve(chunks), region);
			Files.writeString(source.resolve(account), "component-bearing inventory fixture");
			Files.createDirectories(source.resolve("custom-mod/empty"));
			Files.writeString(source.resolve("session.lock"), "source lock");
			Files.writeString(source.resolve("level.dat"), "vanilla");
			Files.writeString(source.resolve("level.dat_old"), "fallback");

			Path target = ServerWorldCopy.create(source, "expanded", stage -> {
				check(!Files.exists(parent.resolve("expanded")), "destination was visible before completion");
				check(Files.mismatch(source.resolve(chunks), stage.resolve(chunks)) == -1, "region copy differs");
				Files.writeString(stage.resolve("level.dat"), "expanded");
			});
			check(Files.readString(source.resolve("level.dat")).equals("vanilla"), "source metadata changed");
			check(Files.readString(target.resolve("level.dat")).equals("expanded"), "prepared copy not published");
			for (var path : new Path[]{chunks, account, Path.of("level.dat_old")}) {
				check(Files.mismatch(source.resolve(path), target.resolve(path)) == -1, "copy differs: " + path);
			}
			check(!Files.exists(target.resolve("session.lock")), "source lock copied");
			check(Files.isDirectory(target.resolve("custom-mod/empty")), "empty directory omitted");

			for (String name : new String[]{"expanded", "world", "..", "../outside", "nested/child", "nested\\child"}) {
				reject(() -> ServerWorldCopy.create(source, name, stage -> { throw new AssertionError("invalid target accepted"); }));
			}
			reject(() -> ServerWorldCopy.create(source, "failed", stage -> { throw new IOException("simulated preparation failure"); }));
			check(!Files.exists(parent.resolve("failed")) && !Files.exists(parent.resolve(".ebi-copy-failed.pending")), "failed copy leaked");
			ServerWorldCopy.create(source, "failed", stage -> {});
			reject(() -> ServerWorldCopy.create(source, "race", stage -> {
				Files.createDirectory(parent.resolve("race"));
				Files.writeString(parent.resolve("race/owner"), "someone else");
			}));
			check(Files.readString(parent.resolve("race/owner")).equals("someone else"), "overwrote new destination");
			var busy = Files.createDirectory(parent.resolve(".ebi-copy-busy.pending"));
			reject(() -> ServerWorldCopy.create(source, "busy", stage -> {}));
			check(Files.isDirectory(busy), "removed another migration's reserved folder");

			// Windows test accounts can lack symlink privileges.
			var link = source.resolve("linked-storage");
			try {
				Files.createSymbolicLink(link, parent);
			} catch (UnsupportedOperationException | IOException e) {
				return;
			}
			var linkedWorld = Files.createSymbolicLink(parent.resolve("world-alias"), source);
			reject(() -> ServerWorldCopy.create(linkedWorld.resolve("."), "alias-copy", stage -> {}));
			reject(() -> ServerWorldCopy.create(source, "linked", stage -> {}));
			check(!Files.exists(parent.resolve("linked")), "published a partial linked world");
			check(Files.isSymbolicLink(link), "touched source symlink");
		} finally {
			try (var paths = Files.walk(parent)) {
				for (var path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
			}
		}
	}

	private interface Action { void run() throws IOException; }

	private static void reject(Action action) throws IOException {
		try {
			action.run();
			throw new AssertionError("Expected migration to stop");
		} catch (IOException expected) {
			// The caller checks the destination and source after rejection.
		}
	}

	private static void check(boolean ok, String message) {
		if (!ok) throw new AssertionError(message);
	}
}
