package nl.enjarai.recursiveresources.pack;

import net.minecraft.resource.*;
import net.minecraft.resource.ResourcePackProfile.InsertionPosition;
import net.minecraft.text.Text;
import nl.enjarai.recursiveresources.util.ResourcePackUtils;
import org.apache.commons.lang3.StringUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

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
        try (Stream<Path> stream = Files.list(rootPath)) {
            stream.filter(ResourcePackUtils::isFolderButNotFolderBasedPack)
                    .forEach(folder -> processFolder(folder, profileAdder));
        } catch (IOException e) {
            // Ignore, similar to listFiles returning null
        }
    }

    public void processFolder(File folder, Consumer<ResourcePackProfile> profileAdder) {
        processFolder(folder.toPath(), profileAdder);
    }

    public void processFolder(Path folder, Consumer<ResourcePackProfile> profileAdder) {
        if (ResourcePackUtils.isFolderBasedPack(folder)) {
            addPack(folder, profileAdder);
            return;
        }

        List<Path> zipFiles = new ArrayList<>();
        List<Path> nestedFolders = new ArrayList<>();

        try (Stream<Path> stream = Files.list(folder)) {
            stream.forEach(path -> {
                if (Files.isRegularFile(path) && path.getFileName().toString().endsWith(".zip")) {
                    zipFiles.add(path);
                } else if (Files.isDirectory(path)) {
                    nestedFolders.add(path);
                }
            });
        } catch (IOException e) {
            return;
        }

        for (Path zipFile : zipFiles) {
            addPack(zipFile, profileAdder);
        }

        for (Path nestedFolder : nestedFolders) {
            processFolder(nestedFolder, profileAdder);
        }
    }

    public void addPack(File fileOrFolder, Consumer<ResourcePackProfile> profileAdder) {
        addPack(fileOrFolder.toPath(), profileAdder);
    }

    public void addPack(Path fileOrFolder, Consumer<ResourcePackProfile> profileAdder) {
        String displayName = fileOrFolder.getFileName().toString();
        String name = "file/" + rootPath.relativize(fileOrFolder).toString().replace('\\', '/');
        ResourcePackProfile info;
        Path filePath = rootPath.relativize(fileOrFolder);
        FolderedPackSource packSource = new FolderedPackSource(rootPath, filePath);

        if (Files.isDirectory(fileOrFolder)) {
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
