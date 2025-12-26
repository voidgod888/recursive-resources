package nl.enjarai.recursiveresources.pack;

import net.minecraft.resource.*;
import net.minecraft.resource.ResourcePackProfile.InsertionPosition;
import net.minecraft.text.Text;
import nl.enjarai.recursiveresources.util.ResourcePackUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class NestedFolderPackProvider implements ResourcePackProvider {
    protected File root;
    protected int rootLength;
    protected Path rootPath;

    public NestedFolderPackProvider(File root) {
        this.root = root;
        this.rootLength = root.getAbsolutePath().length();
        this.rootPath = root.toPath();
    }

    @Override
    public void register(Consumer<ResourcePackProfile> profileAdder) {
        // Sync rootPath if root file has changed (e.g. by subclass)
        if (rootPath == null || !rootPath.toFile().equals(root)) {
            rootPath = root.toPath();
            rootLength = root.getAbsolutePath().length();
        }

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(rootPath)) {
            for (Path path : stream) {
                if (ResourcePackUtils.isFolderButNotFolderBasedPack(path)) {
                    processFolder(path, profileAdder);
                }
            }
        } catch (IOException e) {
            // Ignore, consistent with original behavior
        }
    }

    public void processFolder(File folder, Consumer<ResourcePackProfile> profileAdder) {
        processFolder(folder.toPath(), profileAdder);
    }

    public void processFolder(Path folder, Consumer<ResourcePackProfile> profileAdder) {
        if (ResourcePackUtils.isFolderBasedPack(folder)) {
            addPack(folder, true, profileAdder);
            return;
        }

        List<Path> zipFiles = new ArrayList<>();
        List<Path> nestedFolders = new ArrayList<>();

        try {
            Files.walkFileTree(folder, EnumSet.noneOf(FileVisitOption.class), 1, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (attrs.isRegularFile() && file.toString().endsWith(".zip")) {
                        zipFiles.add(file);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    if (dir.equals(folder)) return FileVisitResult.CONTINUE;
                    nestedFolders.add(dir);
                    return FileVisitResult.SKIP_SUBTREE;
                }
            });
        } catch (IOException e) {
            return;
        }

        for (Path zipFile : zipFiles) {
            addPack(zipFile, false, profileAdder);
        }

        for (Path nestedFolder : nestedFolders) {
            processFolder(nestedFolder, profileAdder);
        }
    }

    public void addPack(File fileOrFolder, Consumer<ResourcePackProfile> profileAdder) {
        addPack(fileOrFolder.toPath(), fileOrFolder.isDirectory(), profileAdder);
    }

    protected void addPack(Path fileOrFolder, boolean isDirectory, Consumer<ResourcePackProfile> profileAdder) {
        String displayName = fileOrFolder.getFileName().toString();

        Path relativePath = rootPath.relativize(fileOrFolder);
        String name = "file/" + relativePath.toString().replace('\\', '/');

        ResourcePackProfile info;
        // Check both isDirectory flag and file type to ensure correct factory
        if (isDirectory) {
            info = ResourcePackProfile.create(
                    new ResourcePackInfo(name, Text.literal(displayName), ResourcePackSource.NONE, Optional.empty()),
                    new DirectoryResourcePack.DirectoryBackedFactory(fileOrFolder),
                    ResourceType.CLIENT_RESOURCES,
                    new ResourcePackPosition(false, InsertionPosition.TOP, false)
            );
        } else {
            info = ResourcePackProfile.create(
                    new ResourcePackInfo(name, Text.literal(displayName), ResourcePackSource.NONE, Optional.empty()),
                    new ZipResourcePack.ZipBackedFactory(fileOrFolder.toFile()),
                    ResourceType.CLIENT_RESOURCES,
                    new ResourcePackPosition(false, InsertionPosition.TOP, false)
            );
        }

        if (info != null) {
            profileAdder.accept(info);
        }
    }
}
