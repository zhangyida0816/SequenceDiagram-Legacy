param([Parameter(Mandatory)][string]$Jdk8)
$ErrorActionPreference = 'Stop'
$javac = Join-Path $Jdk8 'bin/javac.exe'
$java = Join-Path $Jdk8 'bin/java.exe'
$version = (& $javac -version 2>&1 | Out-String).Trim()
if ($version -notmatch '^javac 1[.]8[.]') { throw "Use a JDK 8 compiler, found $version" }
Write-Output $version
$dir = (New-Item -ItemType Directory -Path ("build/java8-" + [guid]::NewGuid().ToString("N"))).FullName
$cases = (Resolve-Path 'validation/dispatch').Path
$runner = @('public class Runner { public static void main(String[] args) {')
$files = @()
foreach ($case in Get-ChildItem -LiteralPath $cases -Filter 'Root.java' -Recurse | Sort-Object FullName) {
    $text = Get-Content -LiteralPath $case.FullName -Encoding utf8 -Raw
    if ($text -notmatch '^package (\w+);') { throw "Missing package in $case" }
    $packageName = $Matches[1]
    $folder = New-Item -ItemType Directory -Path (Join-Path $dir $packageName)
    $path = Join-Path $folder.FullName 'Root.java'
    $instrumented = $text -replace '(void (\w+Leaf)\(\)\s*\{)', '$1System.out.print(" $2");'
    Set-Content -LiteralPath $path -Value $instrumented -Encoding utf8NoBOM
    $files += $path
    $runner += 'System.out.print("' + $case.Directory.Name + '"); new ' + $packageName + '.Root().entry(); System.out.println();'
}
$runner += '}}'
$main = Join-Path $dir 'Runner.java'
Set-Content -LiteralPath $main -Value $runner -Encoding utf8NoBOM
$files += $main
$files += (Get-ChildItem sample-java8/src/demo -Filter '*.java').FullName
& $javac -proc:none -encoding UTF-8 -d $dir $files
if ($LASTEXITCODE) { throw 'Cannot compile Java 8 samples' }
$observed = & $java -cp $dir Runner
if ($LASTEXITCODE) { throw 'Cannot execute Java 8 samples' }
$observed | Set-Content -Encoding utf8NoBOM -LiteralPath (Join-Path $dir 'runtime8.txt')
$expected = Get-Content -LiteralPath (Join-Path $cases 'runtime8.txt') -Encoding utf8
if (Compare-Object $expected $observed -CaseSensitive) { throw 'Leaf calls differ from runtime8.txt' }
Write-Output "JDK 8 verified $($observed.Count) cases."
foreach ($demo in 'Example', 'DelegationDemo', 'DispatchDemo', 'StabilityDemo', 'ReleaseDemo') {
    & $java -cp $dir "demo.$demo"
    if ($LASTEXITCODE) { throw "Java 8 sample failed $demo" }
}
