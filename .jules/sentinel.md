## 2024-03-24 - Path Traversal in Path.startsWith
**Vulnerability:** `Path.startsWith` checks components but does not normalize `..` segments by default. This allows bypassing checks like `path.startsWith(root)` if `path` contains `../`.
**Learning:** `Path.toAbsolutePath()` does not imply `Path.normalize()`.
**Prevention:** Always use `path.normalize().startsWith(root.normalize())` when verifying if a path is inside another.

## 2024-05-22 - Infinite Recursion via Symbolic Links
**Vulnerability:** Recursive directory traversal without checking for symbolic links can lead to `StackOverflowError` (DoS) if a symlink loop exists.
**Learning:** `File.isDirectory()` follows symbolic links by default.
**Prevention:** Explicitly check `!Files.isSymbolicLink(path)` before traversing into a directory.
