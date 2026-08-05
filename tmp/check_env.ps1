$candidates = @("$env:USERPROFILE\.m2", "C:\Program Files\Java", "C:\Program Files\Eclipse Adoptium", "C:\Program Files\Microsoft", "$env:JAVA_HOME")
foreach ($c in $candidates) {
  if ($c -and (Test-Path $c)) { Write-Output "FOUND: $c"; Get-ChildItem $c | Select-Object -ExpandProperty Name }
}
Write-Output "---mvnw---"
Test-Path mvnw
Test-Path mvnw.cmd
Write-Output "---where---"
where.exe mvn 2>$null
where.exe javac 2>$null
where.exe java 2>$null
Write-Output "---PATH---"
$env:PATH
