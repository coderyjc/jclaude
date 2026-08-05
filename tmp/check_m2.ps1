$m2 = "$env:USERPROFILE\.m2\repository"
Write-Output "m2 root: $m2"
Get-ChildItem -Path $m2 -Directory -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Name
Write-Output "---check sqlite---"
$sqlite = Get-ChildItem -Path $m2 -Recurse -Filter "*sqlite*" -ErrorAction SilentlyContinue | Select-Object -ExpandProperty FullName
if ($sqlite) { $sqlite } else { Write-Output "no sqlite artifacts" }
