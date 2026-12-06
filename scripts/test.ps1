$ErrorActionPreference = 'Stop'
Set-Location (Resolve-Path (Join-Path $PSScriptRoot '..'))
New-Item -ItemType Directory -Force -Path 'build/classes' | Out-Null
$sources = @(Get-ChildItem 'src/main/java', 'src/test/java' -Recurse -Filter '*.java' | ForEach-Object { $_.FullName })
& javac -encoding UTF-8 -d 'build/classes' @sources
if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed' }
& java -ea -cp 'build/classes' com.airportrent.RentalServiceTest
