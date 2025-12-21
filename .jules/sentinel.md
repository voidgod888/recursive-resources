## 2024-03-24 - Path Traversal in Path.startsWith
**Vulnerability:** `Path.startsWith` checks components but does not normalize `..` segments by default. This allows bypassing checks like `path.startsWith(root)` if `path` contains `../`.
**Learning:** `Path.toAbsolutePath()` does not imply `Path.normalize()`.
**Prevention:** Always use `path.normalize().startsWith(root.normalize())` when verifying if a path is inside another.

## 2024-05-22 - Absolute Path Traversal in Icon Loading
**Vulnerability:** `getIconFileResolver` in `ResourcePackFolderEntry` explicitly allowed absolute paths without validation. This could allow a malicious `folder.json` to trigger reading arbitrary files on the system as icons.
**Learning:** Never trust user input to be a relative path. Always validate that resolved paths are within intended boundaries. Explicitly check for and reject absolute paths if only relative ones are expected.
**Prevention:**
```java
if (path.isAbsolute()) return null;
var resolved = root.resolve(path).normalize();
if (!resolved.startsWith(root)) return null;
```
