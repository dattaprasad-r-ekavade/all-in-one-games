# Decision memo: Wave 3 word list (H8)

Status: **accepted (option A).** Owner chose this on 30 Nov 2026.
Written 30 Nov 2026. Plan: 17.2 F5, 17.5 Wave 3. Card H8.

## 1. What we need

Two English games, offline, in a paid app:

- **Word Search** (`wordsearch`): hide common theme words in an 8×8 to 14×14 grid. Need a pool of everyday words, plus a larger “is this a word?” set is not required (the player selects a run of letters; the engine already knows the hidden list).
- **Secret Word** (`hangman`): one target word, player guesses letters. Need **familiar** answers (not `aalii`). Length band 3–12 in F5; Secret Word should use a tighter band (recommend 4–8).

F5 then: strip profanity and slurs, drop proper nouns, gzip under 1 MB, show the source on the licence screen.

## 2. Options checked

| Source | Licence | Paid-app use | Fit | Verdict |
|---|---|---|---|---|
| **ENABLE / ENABLE2K** (`WORD.LST`) | Public domain. Authors Alan Beale and M. Cooper ask for credit. You may not copyright the list itself. | Yes. Written for game designers. | ~173k words. Fine as a **validity / generator pool**. Too many obscure entries for Secret Word answers. | **Use (validity pool)** |
| **12dicts 6.0.2 `American/2of12.txt`** | Public domain. Alan Beale asks for acknowledgment. | Yes. | ~41k common American words. No phrases, no proper names, no abbreviations. Built for word games. | **Use (playable words)** |
| 12dicts `2of12inf.txt` | Not PD: depends on AGID (Kevin Atkinson). Commercial use allowed **with** the AGID copyright + permission notice. | Yes, more paperwork. | Inflected forms (~82k). Useful later; not needed for v1. | Skip for v1 |
| 12dicts `2of5core.txt` | PD + acknowledgment | Yes | ~4.5k core words. Too small for Word Search themes across packs. | Skip as sole list |
| SCOWL / ESDB (size ≤ 80) | Permissive Atkinson notice; size > 80 pulls in UKACD extra terms | Yes if we stay ≤ 80 | Good spell-check lists; mixed sources. | Unnecessary if ENABLE + 2of12 cover us |
| Wordnik wordlist | MIT | Yes | Aimed at game developers. Extra dependency. | Fine fallback, not first pick |
| dwyl/english-words | Unlicense | Yes | Huge, noisy, proper nouns. | Skip |
| google-10000-english / Norvig `count_1w` | Derived from LDC Google Web 1T. **Commercial use not recommended** without an LDC licence. | **No** | Frequency ranking is tempting. | **Do not use** |
| wordfreq-derived lists | CC BY-SA 4.0 | Share-alike on the derived list | Common-word ranking. | Avoid (copyleft on our asset) |
| EOWL / UKACD | UKACD copyright; notice must be verbatim; EOWL also mixed in OSPD words | Messy | Smaller ENABLE-like list. | Skip |
| NASPA / Collins / Wordle answer lists | Proprietary or ToS-blocked | **No** | Tournament or NYT lists. | **Do not use** |

Sources read 30 Nov 2026: [ENABLE notice](https://github.com/BartMassey/wordlists/blob/main/README-enable2k.txt), [12dicts readme](https://wordlist.aspell.net/12dicts-readme/), [google-10000-english LICENSE](https://github.com/first20hours/google-10000-english/blob/master/LICENSE.md).

## 3. Recommendation

Ship **two files from public-domain Beale lists**, then F5 filters them:

1. **Playable set:** 12dicts 6.0.2 `American/2of12.txt`  
   Secret Word answers and Word Search theme pools. Length 3–12 after F5; Secret Word bank uses 4–8.
2. **Validity / extra pool:** ENABLE2K `WORD.LST`  
   Word Search generator may pick only from the playable set. ENABLE is kept so later word games can test “is this an English word?” without a new H8.

**Do not** rank by Google/Norvig frequency. If a pack needs “easier” words, F5 can prefer shorter 2of12 entries (length is in the file; no extra corpus).

**Themes** (animals, food, nature, …): hand-made in F5 from the playable set, as the F5 card already says. That is our own work, not a third-party theme pack.

**Download (when F5 runs):**

- 12dicts 6.0.2: `https://downloads.sourceforge.net/wordlist/12dicts-6.0.2.zip`  
  Archive SHA-256 recorded by other projects: `64ac1d35acb66b550c7ebc56e080b62e0bad8f5984d72059dc2e05ac48780e52` **[Verify in F5]**
- ENABLE: copy bundled in the wordlist / 12dicts lineage (ENABLE2K). F5 records the exact file hash.

## 4. Licence screen text (draft)

Credit both originators. Do not claim copyright on the word files.

> English word lists in this app come from ENABLE (Alan Beale and M. Cooper), released to the public domain, and from 12dicts (Alan Beale), released to the public domain. Please mention those sources if you reuse the lists. The lists themselves are not copyrighted by Data The Codie.

## 5. What this unblocks

H8 accepted → **F5** (word gzip asset) can start **now**, in parallel with Wave 1/2 tests.  
F5 done → **WS1 and HM1** can start in parallel (two engine lanes, disjoint packages).

Wave 3 still does **not** wait on Wave 1 or Wave 2 reviews.

## 6. Owner choice

Accepted **A** on 30 Nov 2026: ENABLE + 12dicts `2of12.txt`, public domain, credit Beale and Cooper. F5 may start.
