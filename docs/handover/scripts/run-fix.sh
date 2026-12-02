T="$1"; N="$2"; WT="D:/cash-grabs/witgrid-wt/$T"; L="D:/cash-grabs/witgrid-wt/_logs"
mkdir -p "$WT/.cursor"
echo '{"permissions":{"allow":["Read(**)","Write(**)"],"deny":["Shell(*)","Mcp(*:*)","WebFetch(*)"]}}' > "$WT/.cursor/cli.json"
powershell.exe -NoProfile -ExecutionPolicy Bypass -Command "& (Join-Path \$env:LOCALAPPDATA 'cursor-agent\cursor-agent.ps1') -p --trust --output-format text --model grok-4.7-high --workspace '$WT' 'Read the file $L/$N.md and do exactly what it says. Edit files only inside $WT and never edit the .cursor folder.'" < /dev/null > "$L/$N.out.md" 2>&1
echo "exit $?"; tail -25 "$L/$N.out.md"; git -C "$WT" status -s
