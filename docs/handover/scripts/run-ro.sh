N="$1"; WT="D:/cash-grabs/witgrid-wt/$2"; L="D:/cash-grabs/witgrid-wt/_logs"
mkdir -p "$WT/.cursor"
echo '{"permissions":{"allow":["Read(**)"],"deny":["Write(**)","Shell(*)","Mcp(*:*)","WebFetch(*)"]}}' > "$WT/.cursor/cli.json"
powershell.exe -NoProfile -ExecutionPolicy Bypass -Command "& (Join-Path \$env:LOCALAPPDATA 'cursor-agent\cursor-agent.ps1') -p --trust --output-format text --model grok-4.7-high --workspace '$WT' 'Read the file $L/$N.ro.md and do exactly what it says. Do not edit any file. Give the full report as your final answer.'" < /dev/null > "$L/$N.report.md" 2>&1
echo "exit $?"; wc -l "$L/$N.report.md"
