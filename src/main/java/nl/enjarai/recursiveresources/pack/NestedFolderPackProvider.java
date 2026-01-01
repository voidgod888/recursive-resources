package nl.enjarai.recursiveresources.pack;

import net.minecraft.resource.*;
import net.minecraft.resource.ResourcePackProfile.InsertionPosition;
import net.minecraft.text.Text;
import nl.enjarai.recursiveresources.util.ResourcePackUtils;
import org.apache.commons.lang3.StringUtils;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class NestedFolderPackProvider implements ResourcePackProvider {
    protected File root;
    protected int rootLength;
    protected final Path rootPath;

    public NestedFolderPackProvider(File root) {
        this.root = root;
        this.rootLength = root.getAbsolutePath().length();
        Path calculatedRootPath;
        try {
            calculatedRootPath = root.toPath().toRealPath();
        } catch (java.io.IOException e) {
            // Fallback to absolute path if real path cannot be determined (unlikely for root)
            calculatedRootPath = root.toPath().toAbsolutePath();
        }
        this.rootPath = calculatedRootPath;
    }

    @Override
    public void register(Consumer<ResourcePackProfile> profileAdder) {
        File[] folders = root.listFiles(ResourcePackUtils::isFolderButNotFolderBasedPack);

        for (File folder : ResourcePackUtils.wrap(folders)) {
            processFolder(folder, profileAdder);
        }
    }

    public void processFolder(File folder, Consumer<ResourcePackProfile> profileAdder) {
        // Security check: ensure we don't follow symlinks out of the root
        try {
            if (!folder.toPath().toRealPath().startsWith(rootPath)) {
                return;
            }
        } catch (java.io.IOException e) {
            nl.enjarai.recursiveresources.RecursiveResources.LOGGER.error("Failed to resolve canonical path for " + folder, e);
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
