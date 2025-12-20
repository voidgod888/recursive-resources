# Bolt's Journal

## 2025-02-18 - [Reduce Redundant Directory Scans]
**Learning:** `File.listFiles(Filter)` calls `list()` (directory scan) and `stat` internally. Calling it twice on the same directory doubles the I/O work.
**Action:** Consolidate multiple `listFiles` calls into a single call and filter results in memory.
