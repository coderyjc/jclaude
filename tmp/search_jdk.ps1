$dirs = @("D:\dev", "C:\Program Files", "C:\Program Files (x86)")
foreach ($d in $dirs) {
  if (Test-Path $d) {
    Get-ChildItem -Path $d -Recurse -Filter "javac.exe" -ErrorAction SilentlyContinue -Depth 5 | Select-Object -ExpandProperty FullName
  }
}
Write-Output "---java.exe search---"
foreach ($d in $dirs) {
  if (Test-Path $d) {
    Get-ChildItem -Path $d -Recurse -Filter "java.exe" -ErrorAction SilentlyContinue -Depth 5 | Select-Object -ExpandProperty FullName
  }
}
