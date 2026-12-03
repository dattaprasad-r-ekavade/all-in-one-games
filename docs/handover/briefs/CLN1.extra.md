# CLN1: cleanup and optimisation of today's app changes

Owns: the app files changed since commit `af7c8fad` (list: `git diff --name-only af7c8fad HEAD -- app/src`), and only those. Do not touch other files, engine/, or docs.

Behaviour must not change: same look, same motion, same rules, same strings, same public and internal names that other files call (check every caller with grep before renaming anything; prefer not to rename).

Do:
1. Remove dead code from these changes: unused imports, unused private functions, constants and parameters, commented-out code, duplicate blank lines.
2. Performance in draw code: hoist allocations out of per-frame and per-cell draw lambdas (`Path`, `Brush`, `Stroke`, `TextStyle`, `TextLayoutResult`, colour lists, painters) into `remember` or file-level values where their inputs allow; avoid creating lists or maps inside `drawCell`/`Canvas` lambdas every frame; read animated values inside draw lambdas (deferred reads) rather than in composition where that avoids recomposing a whole board each frame.
3. Duplicated helpers: where two of these files contain the same small helper (for example luminance-based text colour, colour lerp, clamp), keep one `internal` copy in the most natural shared file and call it from both. Only within the owned files.
4. Kotlin style per AGENTS.md section 6: four spaces, no wildcard imports, names say what they are, comments explain why. Keep files small.

Do not: change animation durations or easing, change colours, delete tests, weaken tests, or touch anything outside the owned list.

In the handoff, list each change in one line with file and reason, and note anything you saw but left alone because it would change behaviour.
