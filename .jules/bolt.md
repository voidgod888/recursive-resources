## 2024-05-23 - Directory Traversal Optimization
**Learning:** Checking file extensions (string operation) is significantly cheaper than `isFile()` or `isDirectory()` (syscalls).
**Action:** When filtering files, always check cheap properties like names before checking expensive properties like file type or existence.
