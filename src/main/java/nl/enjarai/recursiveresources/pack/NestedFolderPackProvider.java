package nl.enjarai.recursiveresources.pack;

import net.minecraft.resource.*;
import net.minecraft.resource.ResourcePackProfile.InsertionPosition;
import net.minecraft.text.Text;
import nl.enjarai.recursiveresources.util.ResourcePackUtils;
import org.apache.commons.lang3.StringUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class NestedFolderPackProvider implements ResourcePackProvider {
    protected File root;
    protected Path rootPath;
    protected int rootLength;

    public NestedFolderPackProvider(File root) {
        this.root = root;
        this.rootPath = root.toPath();
        this.rootLength = root.getAbsolutePath().length();
    }

    @Override
    public void register(Consumer<ResourcePackProfile> profileAdder) {
        // Optimized register using Path but calling File methods for compatibility
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(rootPath)) {
            for (Path entry : stream) {
                // Check if it is a directory and NOT a pack
                if (ResourcePackUtils.isFolderButNotFolderBasedPack(entry)) {
                    processFolder(entry.toFile(), profileAdder);
                }
            }
        } catch (IOException e) {
            // Ignore
        }
    }

    public void processFolder(File folder, Consumer<ResourcePackProfile> profileAdder) {
        processFolderInternal(folder.toPath(), profileAdder);
    }

    protected void processFolderInternal(Path folder, Consumer<ResourcePackProfile> profileAdder) {
        if (ResourcePackUtils.isFolderBasedPack(folder)) {
            addPack(folder.toFile(), profileAdder);
            return;
        }

        List<Path> zipFiles = new ArrayList<>();
        List<Path> nestedFolders = new ArrayList<>();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
            for (Path entry : stream) {
                try {
                    // Optimization: Use BasicFileAttributes to check type without extra stat calls.
                    BasicFileAttributes attrs = Files.readAttributes(entry, BasicFileAttributes.class);
                    if (attrs.isRegularFile() && entry.toString().endsWith(".zip")) {
                        zipFiles.add(entry);
                    } else if (attrs.isDirectory()) {
                        nestedFolders.add(entry);
                    }
                } catch (IOException e) {
                    // Ignore inaccessible files
                }
            }
        } catch (IOException e) {
            return;
        }

        for (Path zipFile : zipFiles) {
            addPack(zipFile.toFile(), profileAdder);
        }

        for (Path nestedFolder : nestedFolders) {
            processFolder(nestedFolder.toFile(), profileAdder);
        }
    }

    public void addPack(File fileOrFolder, Consumer<ResourcePackProfile> profileAdder) {
        Path path = fileOrFolder.toPath();

        // Use Path logic for name generation (cleaner and robust)
        Path relativePath = rootPath.relativize(path);
        String name = "file/" + relativePath.toString().replace('\\', '/');
        String displayName = fileOrFolder.getName();

        ResourcePackProfile info;
        // FolderedPackSource expects rootPath and relativePath
        FolderedPackSource packSource = new FolderedPackSource(rootPath, relativePath);

        if (fileOrFolder.isDirectory()) {
            info = ResourcePackProfile.create(
                    new ResourcePackInfo(name, Text.literal(displayName), ResourcePackSource.NONE, Optional.empty()),
                    new DirectoryResourcePack.DirectoryBackedFactory(path),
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
