## 2024-03-24 - Path Traversal in Path.startsWith
**Vulnerability:** `Path.startsWith` checks components but does not normalize `..` segments by default. This allows bypassing checks like `path.startsWith(root)` if `path` contains `../`.
**Learning:** `Path.toAbsolutePath()` does not imply `Path.normalize()`.
**Prevention:** Always use `path.normalize().startsWith(root.normalize())` when verifying if a path is inside another.

## 2024-05-22 - Path Traversal in Resource Pack Icon Loading
**Vulnerability:** The mod loaded icon paths for resource pack folders directly from `folder.json` metadata without validation. It allowed absolute paths and relative paths with `..`, enabling potential file existence probing or arbitrary file loading as images.
**Learning:** Even "client-side" mods that load local files need to be careful about paths if they come from metadata files (like `folder.json`) that can be distributed. `Path.resolve()` does not prevent traversal.
**Prevention:** Always validate user-provided paths. Reject absolute paths if they are supposed to be relative. Normalize paths and check if they start with the intended root directory.
