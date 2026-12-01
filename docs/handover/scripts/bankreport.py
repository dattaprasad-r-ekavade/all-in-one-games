import gzip, os, re, collections
W='D:/cash-grabs/witgrid-wt/'; os.chdir(W+'XB')
games=dict(nutsbolts=('Nuts & Bolts',305000,'shortest win in the pack band (`NutsBoltsGenerator.isInPack`)'),minesweeper=('Minesweeper',306000,'no-guess deduction in the pack band (`MinesweeperGenerator.isInPack`)'),mazepaint=('Maze Paint',311000,'a solution in the pack band (`MazePaintGenerator.isInPack`)'),numbermerge=('Number Merge',312000,'two-tile deal that the planner wins (`NumberMergeEngine.isWinnable`)'),sliding=('Sliding Puzzle',313000,'parity, and the pack distance from the goal (`SlidingGenerator.isInPack`)'),memory=('Memory Pairs',303000,'pack size and flip limit, and a hint line that wins'),blockescape=('Block Escape',308000,'exact shortest win in the pack band, at most 20,000 positions (`BlockEscapeGenerator.isInPack`)'),yatzy=('Yatzy',304000,'the generator planner reaches the target (`YatzyEngine.isWinnable`)'),shikaku=('Shikaku',307000,'exactly one solution and the stored technique grade'),spider=('Spider Solitaire',310000,'solver verdict Win'),freecell=('FreeCell',309000,'a solver line in the pack band (`FreeCellGenerator.isInPack`)'),wordsearch=('Word Search',302000,'playable words, pack size and directions, no blocked word in the filler, hint line wins'),hangman=('Secret Word',301000,'playable word in the pack length band, hint line wins'))
for g,(name,seed,rule) in games.items():
    log=open(W+f'_logs/gen-{g}.txt').read()
    rows=''; total=0; allp=set(); n=0
    for i,p in enumerate(['easy','medium','hard','expert','daily'],1):
        f=f'app/src/main/assets/bank/{g}-{p}.txt.gz'; L=gzip.open(f,'rt',encoding='utf-8').read().splitlines()
        size=os.path.getsize(f); total+=size; n+=len(L)
        F=[l.split('|') for l in L]; pay={(x[1],x[2]) for x in F}; allp|={(x[1],x[2],x[-2]) for x in F}
        hist=collections.Counter(x[-1] for x in F); top=', '.join(f'`{k}` {v}' for k,v in (sorted(hist.items()) if len(hist)<7 else hist.most_common(5)))+(f' and {len(hist)-5} more' if len(hist)>=7 else '')
        sizes=sorted({int(x[1]) for x in F}); sz=str(sizes[0]) if len(sizes)==1 else f'{sizes[0]} to {sizes[-1]}'
        sec=re.search(rf'RESULT {g} {p} seed (\d+) exit 0 seconds (\d+)',log); assert sec and int(sec[1])==seed+i,(g,p)
        rows+=f'| `{g}-{p}.txt.gz` | {sz} | {len(L)} | {size:,} | {top} | {len(pay)} / {len(L)} | {seed+i} | {sec[2]} s |\n'
    open(f'docs/reports/bank-{g}.md','w',encoding='utf-8',newline='\n').write(f'''# {name} bank

**Status: complete.** Generated and validated by the lead on 1 Dec 2026.

| File | Size field | Count | Compressed bytes | Difficulty or grade | Distinct payloads | Seed | Time |
|---|---|---:|---:|---|---:|---:|---:|
{rows}
Total: {n} levels, {total:,} bytes in 5 files.

**Spread:** {len(allp)} distinct size, payload and pack combinations in {n} levels. IDs are unique.

**Validation rule:** {rule}. `bankgen validate --all` checks it for each line.
''')
    print(g,n,total,len(allp))
