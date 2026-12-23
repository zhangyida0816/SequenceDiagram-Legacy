param(
    [Parameter(Mandatory)][string]$IdeaHome,
    [Parameter(Mandatory)][string]$JbrHome,
    [Parameter(Mandatory)][string]$GradleHome,
    [switch]$Stress,
    [string]$Zip = 'build/distributions/SequenceDiagram-Legacy-1.5.6.2-IDEA2024.2.zip'
)
$ErrorActionPreference = 'Stop'
$IdeaHome = (Resolve-Path -LiteralPath $IdeaHome).Path
$info = Get-Content "$IdeaHome/product-info.json" -Raw | ConvertFrom-Json
if ($info.buildNumber -ne '242.21829.142') { throw "Wrong IDEA SDK" }
$launch = $info.launch | Where-Object { $_.os -eq 'Windows' -and $_.arch -eq 'amd64' } | Select-Object -First 1
$vm = ($launch.additionalJvmArguments -replace '%IDE_HOME%', $IdeaHome) | Where-Object { $_ -notmatch 'paths.selector|splash' }
$dir = (New-Item -ItemType Directory -Path ("build/zip-" + [guid]::NewGuid().ToString("N"))).FullName
Expand-Archive -LiteralPath $Zip -DestinationPath "$dir/plugins"
$cp = "$IdeaHome/lib/*;$IdeaHome/lib/modules/*;$IdeaHome/plugins/java/lib/*;$IdeaHome/plugins/java/lib/modules/*;$IdeaHome/plugins/Kotlin/lib/*;$GradleHome/lib/junit-4.13.2.jar;$GradleHome/lib/hamcrest-core-1.3.jar;$GradleHome/lib/plugins/opentest4j-1.3.0.jar;$dir/plugins/SequenceDiagram-Legacy151/lib/*;$dir/classes"
$files = (Get-ChildItem src/test/java -Recurse -Filter *.java).FullName
$tests = @('local.sequence.legacy151.LegacyTest', 'local.sequence.legacy151.ReviewTest', 'local.sequence.legacy151.RepairTest', 'local.sequence.legacy151.AuditTest', 'local.sequence.legacy151.EdgeTest', 'local.sequence.legacy151.StabilityTest', 'local.sequence.legacy151.ReleaseAuditTest', 'local.sequence.legacy151.DispatchSafetyTest', 'local.sequence.legacy151.DispatchMatrixTest', 'local.sequence.legacy151.ReleaseReadinessTest', 'local.sequence.legacy151.HorizontalDragTest', 'local.sequence.legacy151.MouseDragTest')
if ($Stress) {
    $files += (Resolve-Path 'validation/StressTest.java').Path
    $files += (Resolve-Path 'validation/FieldCostTest.java').Path
    $tests += @('local.sequence.legacy151.StressTest','local.sequence.legacy151.FieldCostTest')
}
& "$env:JAVA_HOME/bin/javac.exe" -proc:none -encoding UTF-8 -cp $cp -d "$dir/classes" $files
if ($LASTEXITCODE) { throw "Test compilation failed" }
& "$JbrHome/bin/java.exe" @vm "-Didea.home.path=$IdeaHome" "-Didea.system.path=$dir/system" "-Didea.config.path=$dir/config" `
    "-Didea.plugins.path=$dir/plugins" "-Didea.log.path=$dir/log" "-Didea.force.use.core.classloader=true" `
    "-Didea.use.core.classloader.for.plugin.path=true" "-Djava.awt.headless=true" "-Didea.is.unit.test=true" `
    "-Djava.util.prefs.PreferencesFactory=local.sequence.legacy151.MemoryPreferences" "-Dhttp.proxyHost=127.0.0.1" "-Dhttp.proxyPort=1" "-Dhttps.proxyHost=127.0.0.1" "-Dhttps.proxyPort=1" `
    -ea -Xmx2g -cp $cp org.junit.runner.JUnitCore @tests
if ($LASTEXITCODE) { throw "ZIP test failed" }
Get-FileHash -LiteralPath $Zip -Algorithm SHA256
