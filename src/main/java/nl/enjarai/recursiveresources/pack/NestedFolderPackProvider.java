package nl.enjarai.recursiveresources.pack;

import net.minecraft.resource.*;
import net.minecraft.resource.ResourcePackProfile.InsertionPosition;
import net.minecraft.text.Text;
import nl.enjarai.recursiveresources.util.ResourcePackUtils;
import org.apache.commons.lang3.StringUtils;

import nl.enjarai.recursiveresources.RecursiveResources;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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

        Set<Path> visited = new HashSet<>();
        Path rootRealPath = null;
        try {
            rootRealPath = root.toPath().toRealPath();
            // Add root to visited to prevent traversing back up to it if it's symlinked
            visited.add(rootRealPath);
        } catch (IOException e) {
            RecursiveResources.LOGGER.error("Failed to resolve root path: " + root, e);
        }

        if (rootRealPath != null) {
            for (File folder : ResourcePackUtils.wrap(folders)) {
                processFolder(folder, profileAdder, visited, rootRealPath);
            }
        }
    }

    public void processFolder(File folder, Consumer<ResourcePackProfile> profileAdder) {
        try {
            processFolder(folder, profileAdder, new HashSet<>(), root.toPath().toRealPath());
        } catch (IOException e) {
            RecursiveResources.LOGGER.error("Failed to resolve root path for single folder process: " + root, e);
        }
    }

    protected void processFolder(File folder, Consumer<ResourcePackProfile> profileAdder, Set<Path> visited, Path rootRealPath) {
        // Security: Prevent infinite recursion and path traversal
        try {
            Path realPath = folder.toPath().toRealPath();
            if (!visited.add(realPath)) {
                return; // Cycle detected
            }
            // Ensure we don't escape the root directory (defense in depth)
            if (!realPath.startsWith(rootRealPath)) {
                return; // Path escaped root
            }
        } catch (IOException e) {
            RecursiveResources.LOGGER.error("Failed to resolve path: " + folder, e);
            return;
        }

        if (ResourcePackUtils.isFolderBasedPack(folder)) {
            addPack(folder, profileAdder);
            return;
        }

        File[] files = folder.listFiles();
        if (files == null) return;

        // Separate files and folders to process them in the correct order:
        // zips first, then nested folders.
        List<File> zipFiles = new ArrayList<>();
        List<File> nestedFolders = new ArrayList<>();

        for (File file : files) {
            if (file.isFile() && file.getName().endsWith(".zip")) {
                zipFiles.add(file);
            } else if (file.isDirectory()) {
                nestedFolders.add(file);
            }
        }

        for (File zipFile : zipFiles) {
            addPack(zipFile, profileAdder);
        }

        for (File nestedFolder : nestedFolders) {
            processFolder(nestedFolder, profileAdder, visited, rootRealPath);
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
