$ErrorActionPreference = 'Stop'
Set-Location (Resolve-Path (Join-Path $PSScriptRoot '..'))
if (-not (Get-Command javac -ErrorAction SilentlyContinue)) { throw 'Java 21 JDK required. Install a JDK, not only a JRE.' }
New-Item -ItemType Directory -Force -Path 'build/classes' | Out-Null
$sources = @(Get-ChildItem 'src/main/java' -Recurse -Filter '*.java' | ForEach-Object { $_.FullName })
& javac -encoding UTF-8 -d 'build/classes' @sources
if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed' }
& java -cp 'build/classes' com.airportrent.App
