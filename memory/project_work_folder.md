---
name: project_work_folder
description: User's working directory constraint - all work happens in docs/demo data folder
type: project
---

Work only in `docs/demo data` folder. Read any files needed, but all writes and edits happen only there.

**Why:** User explicitly specified this folder as the workspace boundary for our session.
**How to apply:** Before any write operation, verify the target path is within `docs/demo data`.
