package nl.enjarai.recursiveresources.pack;

import net.minecraft.resource.*;
import net.minecraft.resource.ResourcePackProfile.InsertionPosition;
import net.minecraft.text.Text;
import nl.enjarai.recursiveresources.util.ResourcePackUtils;
import org.apache.commons.lang3.StringUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class NestedFolderPackProvider implements ResourcePackProvider {
    protected File root;
    protected int rootLength;

    public NestedFolderPackProvider(File root) {
        this.root = root;
        this.rootLength = root.getAbsolutePath().length();
    }

    @Override
    public void register(Consumer<ResourcePackProfile> profileAdder) {
        File[] folders = root.listFiles(ResourcePackUtils::isFolderButNotFolderBasedPack);

        for (File folder : ResourcePackUtils.wrap(folders)) {
            processFolder(folder, profileAdder);
        }
    }

    public void processFolder(File folder, Consumer<ResourcePackProfile> profileAdder) {
        processFolder(folder.toPath(), profileAdder);
    }

    public void processFolder(Path folder, Consumer<ResourcePackProfile> profileAdder) {
        // Optimization: Use Files.walkFileTree with depth 1 to list files and get attributes in one go.
        // This avoids separate stat calls for isDirectory() and checks pack.mcmeta existence within the stream.

        final boolean[] isPack = {false};
        List<Path> nestedFolders = new ArrayList<>();
        List<Path> zipFiles = new ArrayList<>();

        try {
            Files.walkFileTree(folder, Collections.emptySet(), 1, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    String fileName = file.getFileName().toString();
                    if (fileName.equals("pack.mcmeta")) {
                         isPack[0] = true;
                         return FileVisitResult.TERMINATE;
                    }
                    if (fileName.endsWith(".zip")) {
                        zipFiles.add(file);
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                    if (dir.equals(folder)) return FileVisitResult.CONTINUE;
                    nestedFolders.add(dir);
                    return FileVisitResult.SKIP_SUBTREE; // Don't descend automatically
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) throws IOException {
                    // Ignore access errors
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
             // If we can't list the directory, we just abort processing this folder
             return;
        }

        if (isPack[0]) {
            addPack(folder.toFile(), profileAdder);
            return;
        }

        for (Path zipFile : zipFiles) {
            addPack(zipFile.toFile(), profileAdder);
        }

        for (Path nestedFolder : nestedFolders) {
            processFolder(nestedFolder, profileAdder);
        }
    }

    public void addPack(File fileOrFolder, Consumer<ResourcePackProfile> profileAdder) {
        String displayName = fileOrFolder.getName();
        String name = "file/" + StringUtils.removeStart(
                fileOrFolder.getAbsolutePath().substring(rootLength).replace('\\', '/'), "/");
        ResourcePackProfile info;
        Path rootPath = root.toPath();
        Path filePath = rootPath.relativize(fileOrFolder.toPath());
        FolderedPackSource packSource = new FolderedPackSource(rootPath, filePath);

        if (fileOrFolder.isDirectory()) {
            info = ResourcePackProfile.create(
                    new ResourcePackInfo(name, Text.literal(displayName), ResourcePackSource.NONE, Optional.empty()),
                    new DirectoryResourcePack.DirectoryBackedFactory(fileOrFolder.toPath()),
                    ResourceType.CLIENT_RESOURCES,
                    new ResourcePackPosition(false, InsertionPosition.TOP, false)
            );
        } else {
            info = ResourcePackProfile.create(
                    new ResourcePackInfo(name, Text.literal(displayName), ResourcePackSource.NONE, Optional.empty()),
                    new ZipResourcePack.ZipBackedFactory(fileOrFolder),
                    ResourceType.CLIENT_RESOURCES,
                    new ResourcePackPosition(false, InsertionPosition.TOP, false)
            );
        }

        if (info != null) {
            profileAdder.accept(info);
        }
    }
}
