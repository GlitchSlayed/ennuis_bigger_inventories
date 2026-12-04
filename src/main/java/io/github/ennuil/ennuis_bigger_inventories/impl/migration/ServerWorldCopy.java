package io.github.ennuil.ennuis_bigger_inventories.impl.migration;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;

final class ServerWorldCopy {
	@FunctionalInterface
	interface Prepare {
		void run(Path copy) throws IOException;
	}

	private ServerWorldCopy() {}

	/** The caller holds Minecraft's source session lock until publication completes. */
	static Path create(Path source, String name, Prepare prepare) throws IOException {
		if (name.isBlank() || name.equals(".") || name.equals("..") || name.contains("/")
				|| name.contains("\\") || name.contains(":") || Path.of(name).isAbsolute()) {
			throw new IOException("Choose a single new world folder name");
		}
		Path selected = source.toAbsolutePath().normalize();
		if (Files.isSymbolicLink(selected)) throw new IOException("Source world is a symbolic link: " + selected);
		Path world = selected.toRealPath();
		Path parent = world.getParent();
		if (parent == null) throw new IOException("Cannot stage a sibling of a filesystem root");
		Path target = parent.resolve(name);
		if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Destination already exists: " + target);
		if (!Files.isRegularFile(world.resolve("level.dat"), LinkOption.NOFOLLOW_LINKS)) {
			throw new IOException("Source has no regular primary level.dat: " + world);
		}

		// A fixed staging name reserves this destination across simultaneous migration processes.
		Path stage = Files.createDirectory(parent.resolve(".ebi-copy-" + name + ".pending"));
		try {
			Files.walkFileTree(world, new SimpleFileVisitor<>() {
				@Override
				public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
					if (!dir.equals(world)) Files.createDirectory(stage.resolve(world.relativize(dir)));
					return FileVisitResult.CONTINUE;
				}

				@Override
				public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
					if (file.equals(world.resolve("session.lock"))) return FileVisitResult.CONTINUE;
					if (!attrs.isRegularFile()) throw new IOException("Cannot copy linked or special world entry: " + file);
					Path copy = stage.resolve(world.relativize(file));
					Files.copy(file, copy, LinkOption.NOFOLLOW_LINKS, StandardCopyOption.COPY_ATTRIBUTES);
					if (!Files.isRegularFile(copy, LinkOption.NOFOLLOW_LINKS) || Files.mismatch(file, copy) != -1) {
						throw new IOException("Copy verification failed: " + file);
					}
					return FileVisitResult.CONTINUE;
				}
			});
			prepare.run(stage);
			if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Destination appeared during migration: " + target);
			Files.move(stage, target, StandardCopyOption.ATOMIC_MOVE);
			return target;
		} catch (IOException | RuntimeException failure) {
			try {
				deleteStage(stage);
			} catch (IOException cleanup) {
				failure.addSuppressed(cleanup);
			}
			throw failure;
		}
	}

	private static void deleteStage(Path stage) throws IOException {
		Files.walkFileTree(stage, new SimpleFileVisitor<>() {
			@Override
			public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
				Files.delete(file);
				return FileVisitResult.CONTINUE;
			}

			@Override
			public FileVisitResult postVisitDirectory(Path dir, IOException failure) throws IOException {
				if (failure != null) throw failure;
				Files.delete(dir);
				return FileVisitResult.CONTINUE;
			}
		});
	}
}
