## 2024-03-24 - Path Traversal in Path.startsWith
**Vulnerability:** `Path.startsWith` checks components but does not normalize `..` segments by default. This allows bypassing checks like `path.startsWith(root)` if `path` contains `../`.
**Learning:** `Path.toAbsolutePath()` does not imply `Path.normalize()`.
**Prevention:** Always use `path.normalize().startsWith(root.normalize())` when verifying if a path is inside another.

## 2024-05-22 - Absolute Path Requirement for startsWith
**Vulnerability:** When checking if a resolved path is within a root directory, `startsWith` may fail correctly or securely if both paths are not absolute. `Path.resolve` can result in relative paths that don't match an absolute root, or vice-versa.
**Learning:** `path.startsWith(root)` only works reliably if both `path` and `root` are absolute and normalized.
**Prevention:** Always convert both the path being checked and the root path to absolute paths using `.toAbsolutePath()` before normalizing and comparing.
