## 2024-03-24 - Path Traversal in Path.startsWith
**Vulnerability:** `Path.startsWith` checks components but does not normalize `..` segments by default. This allows bypassing checks like `path.startsWith(root)` if `path` contains `../`.
**Learning:** `Path.toAbsolutePath()` does not imply `Path.normalize()`.
**Prevention:** Always use `path.normalize().startsWith(root.normalize())` when verifying if a path is inside another.

## 2024-03-24 - Path Traversal in ResourcePackFolderEntry
**Vulnerability:** `ResourcePackFolderEntry.getIconFileResolver` allowed resolving icon paths defined in `folder.json` relative to the root directory without validation. A malicious path like `../../etc/passwd` could escape the intended directory.
**Learning:** External input (like JSON configuration) converted to `Path` objects must always be validated against a root directory using `normalize()` and `startsWith()` before file access.
**Prevention:** Implemented strict path validation in `getIconFileResolver` to ensure the resolved path starts with the normalized root path and rejects absolute paths.
