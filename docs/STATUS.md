# Witgrid build status

Generated 30 Nov 2026 from `docs/TASKS.md` and the lane logs in `../witgrid-wt/_logs/`. Regenerate it rather than editing by hand.

**11 of 171 task cards are done and 98 more are built and waiting for review and tests.** The built cards sit on unmerged `lane/<ID>` branches. They were written on a PC with no JDK, so none of them has been compiled yet. 26 of 26 lanes have had their static-review fixes applied (117 findings in total).

## All cards

```mermaid
pie showData
    title Task cards by stage (171)
    "Done" : 11
    "Built, in review" : 96
    "In progress" : 2
    "Not started" : 62
```

## By area

█ done   ▒ built, in review or in progress   ░ not started

```text
All tasks                      ██▒▒▒▒▒▒▒▒▒▒▒▒▒░░░░░░░░░   11 done   98 built/active  of 171

Launch                         ██▒▒░░░░░░░░░░░░░░░░░░░░    1 done    1 built/active  of 11
Expansion foundations          ██████████████▒▒▒░░░░░░░    4 done    1 built/active  of 7
Wave 1: Solo games             ██▒▒▒▒▒▒▒▒▒▒▒▒▒▒░░░░░░░░    6 done   40 built/active  of 69
Wave 2: Against the computer   ▒▒▒▒▒▒▒▒▒▒▒▒▒▒▒▒▒▒▒░░░░░    0 done   56 built/active  of 71
Wave 3: Word games             ░░░░░░░░░░░░░░░░░░░░░░░░    0 done    0 built/active  of 13
```

## By game

● done   ◐ built, in review   ○ not started. One mark per card, in card order (engine cards, board, bank, intro and config).

```text
Nuts & Bolts       ● ● ◐ ◐ ○ ○
Minesweeper        ● ● ◐ ◐ ◐ ○ ○
Maze Paint         ◐ ◐ ◐ ◐ ○ ○
Number Merge       ◐ ◐ ◐ ◐ ○ ○
Sliding Puzzle     ◐ ◐ ◐ ◐ ○ ○
Memory Pairs       ◐ ◐ ◐ ◐ ○ ○
Block Escape       ◐ ◐ ◐ ◐ ○ ○
Yatzy              ◐ ◐ ◐ ◐ ○ ○
Shikaku            ◐ ◐ ◐ ◐ ◐ ○ ○
Spider Solitaire   ● ◐ ◐ ◐ ○ ○
FreeCell           ● ◐ ◐ ◐ ○ ○
Tic-Tac-Toe        ◐ ◐ ◐ ◐ ○
Four in a Row      ◐ ◐ ◐ ◐ ○
Mancala            ◐ ◐ ◐ ◐ ○
Reversi            ◐ ◐ ◐ ◐ ○
Dots and Boxes     ◐ ◐ ◐ ◐ ○
Sea Battle         ◐ ◐ ◐ ◐ ○
Checkers           ◐ ◐ ◐ ◐ ○
Chain Burst        ◐ ◐ ◐ ◐ ○
Hearts             ◐ ◐ ◐ ◐ ○
Spades             ◐ ◐ ◐ ◐ ○
Crazy Eights       ◐ ◐ ◐ ◐ ○
Dominoes           ◐ ◐ ◐ ◐ ○
Ludo               ◐ ◐ ◐ ◐ ○
Chess              ◐ ◐ ◐ ◐ ○
Word Search        ○ ○ ○ ○ ○ ○
Secret Word        ○ ○ ○ ○ ○ ○
```

## Review and fixes by lane

Each lane is one branch with its spec tests merged. Findings are the items a static reviewer sent to the fix pass.

```mermaid
xychart-beta
    title "Review findings per lane"
    x-axis ["AIF", "NB", "MI", "MP", "NM", "SL", "ME", "BE", "YA", "SH", "SP", "FC", "TT", "FR", "MA", "RV", "DB", "SB", "CK", "CH", "HE", "SD", "CE", "DO", "LU", "CC"]
    y-axis "Findings" 0 --> 10
    bar [3, 3, 3, 5, 4, 0, 4, 6, 5, 4, 4, 5, 4, 6, 5, 3, 4, 6, 7, 4, 5, 9, 7, 4, 4, 3]
```

| Lane | Game | Wave | Family | Branch | Findings | Fix |
|---|---|---|---|---|---:|---|
| AIF | AI kit (shared) | Foundations | - | `lane/AIF` | 3 | Fixed |
| NB | Nuts & Bolts | Wave 1 | B | `lane/NB` | 3 | Fixed |
| MI | Minesweeper | Wave 1 | B | `lane/MI` | 3 | Fixed |
| MP | Maze Paint | Wave 1 | B | `lane/MP` | 5 | Fixed |
| NM | Number Merge | Wave 1 | B | `lane/NM` | 4 | Fixed |
| SL | Sliding Puzzle | Wave 1 | B | `lane/SL` | 0 | No fixes needed |
| ME | Memory Pairs | Wave 1 | B | `lane/ME` | 4 | Fixed |
| BE | Block Escape | Wave 1 | B | `lane/BE` | 6 | Fixed |
| YA | Yatzy | Wave 1 | B | `lane/YA` | 5 | Fixed |
| SH | Shikaku | Wave 1 | A | `lane/SH` | 4 | Fixed |
| SP | Spider Solitaire | Wave 1 | B | `lane/SP` | 4 | Fixed |
| FC | FreeCell | Wave 1 | B | `lane/FC` | 5 | Fixed |
| TT | Tic-Tac-Toe | Wave 2 | C | `lane/TT` | 4 | Fixed |
| FR | Four in a Row | Wave 2 | C | `lane/FR` | 6 | Fixed |
| MA | Mancala | Wave 2 | C | `lane/MA` | 5 | Fixed |
| RV | Reversi | Wave 2 | C | `lane/RV` | 3 | Fixed |
| DB | Dots and Boxes | Wave 2 | C | `lane/DB` | 4 | Fixed, run cut short |
| SB | Sea Battle | Wave 2 | C | `lane/SB` | 6 | Fixed |
| CK | Checkers | Wave 2 | C | `lane/CK` | 7 | Fixed |
| CH | Chain Burst | Wave 2 | C | `lane/CH` | 4 | Fixed |
| HE | Hearts | Wave 2 | C | `lane/HE` | 5 | Fixed |
| SD | Spades | Wave 2 | C | `lane/SD` | 9 | Fixed |
| CE | Crazy Eights | Wave 2 | C | `lane/CE` | 7 | Fixed |
| DO | Dominoes | Wave 2 | C | `lane/DO` | 4 | Fixed |
| LU | Ludo | Wave 2 | C | `lane/LU` | 4 | Fixed |
| CC | Chess | Wave 2 | C | `lane/CC` | 3 | Fixed |

## Not built in this run

- Bank cards (xB) and intro, Continue and config cards (xC): they need `bankgen` and a full `./gradlew check`.
- Word Search and Secret Word: waiting on H8 (word list and licence).
- MIF and CSF: active on the other PC.
- Human cards: H0.1, H1, H4, H5, H7, H6, H8, H9, H10, H11.
