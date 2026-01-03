## 2024-05-23 - Infinite Recursion and Path Traversal in Resource Pack Loading
**Vulnerability:** `NestedFolderPackProvider` followed symbolic links blindly during recursive directory scanning, allowing for infinite recursion (DoS) via symlink loops and arbitrary file access (path traversal) by escaping the root directory.
**Learning:** `File.listFiles()` and `File.getAbsolutePath()` do not resolve symlinks or check for cycles. Recursive directory traversal on user-controlled file systems must always include cycle detection and boundary checks.
**Prevention:**
1. Use `Path.toRealPath()` to resolve symlinks to their canonical locations.
2. Maintain a `Set<Path>` of visited directories to detect and break cycles.
3. Validate that every visited path starts with the trusted root path (`visitedPath.startsWith(rootPath)`) to prevent escaping the sandbox.
