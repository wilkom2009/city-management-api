---
name: ai-execution-report
description: >
  Analyze AI assistant execution metrics including tokens,
  credits, duration and outcomes. Use when reviewing AI
  consumption, execution costs or productivity.
metadata:
  author: "Wilson Koffi KOMLAN"
  version: "1.0.0"
  created: "2026-12-21"
  license: "MIT"
---


## Execution Constraints

- Use the existing python3 interpreter directly.
- This script requires only the Python standard library.
- Do not create or configure virtual environments.
- Do not install dependencies.
- Do not create, modify or delete files or directories.
- Execute only the bundled calculation script.
- If Python is unavailable, stop and report the issue.

## Instructions

1. Extract the provided execution metrics.
2. When all token counts are available, execute
   the bundled script from the repository root:

   python3 .github/skills/ai-execution-report/scripts/calculate_metrics.py \
     --input <input_tokens> \
     --cached <cached_tokens> \
     --output <output_tokens>

3. Use the returned JSON as the authoritative
   source for calculated metrics.
4. Never recalculate these metrics manually.
5. Report missing values or execution errors explicitly.
6. Summarize the execution outcome.
7. Never invent missing metrics.

## Output

Produce a Markdown table containing:

- Model
- Execution duration
- Credits consumed
- Input tokens
- Cached input tokens
- Output tokens
- Cache hit ratio
- Execution errors
- Execution outcome