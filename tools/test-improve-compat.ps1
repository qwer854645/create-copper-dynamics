param([switch]$WithoutImprove,[switch]$WithSable,[switch]$WithFanProviders)
$env:JAVA_HOME='C:\Program Files\Java\jdk-21'
$previousOptions=$env:JAVA_TOOL_OPTIONS
$improvePresent=@(Get-ChildItem run/mods -Filter 'createimp-*.jar').Count -gt 0
$env:JAVA_TOOL_OPTIONS=if($WithoutImprove -or !$improvePresent){''}else{'-Dccd.improveProbe=true'}
$hold='C:\Users\Administrator\AppData\Local\Temp\opencode\improve-test-mods'
New-Item -ItemType Directory -Path $hold -Force | Out-Null
$config=Join-Path $PWD 'run/config/ccd-content.toml'
$original=[IO.File]::ReadAllBytes($config)
$moved=@()
$sableAdded=$false
$sableName='sable-neoforge-1.21.1-2.0.6.jar'
try {
    if($WithSable -and !(Test-Path (Join-Path 'run/mods' $sableName))){
        Copy-Item (Join-Path 'C:\Users\Administrator\AppData\Local\Temp\opencode' $sableName) run/mods
        $sableAdded=$true
    }
    $moved=@(Get-ChildItem run/mods -Filter '*.jar' | Where-Object {
        !($WithSable -and $_.Name -eq $sableName) -and !($WithFanProviders -and $_.Name -match '^(create-shimmer-|twilightforest-|DnDesires-|CreateDragonsPlus-|garnished-|create_more_catalysts-|createnuclear-|createnetherindustry-)') -and ($WithoutImprove -or $_.Name -notmatch '^(createimp-|cloth-config-)')
    } | Select-Object -ExpandProperty Name)
    foreach($name in $moved){Move-Item (Join-Path 'run/mods' $name) $hold}
    $text=[Text.Encoding]::UTF8.GetString($original)
    $text=[regex]::Replace($text,'(?m)^(\s*\w+\s*=\s*)false\s*$','${1}true')
    [IO.File]::WriteAllText($config,$text.Replace('"AUTO"','"ENABLED"').Replace('"DISABLED"','"ENABLED"'))
    $log=if($WithoutImprove){'outputs/improve-absent-tests.log'}else{'outputs/improve-tests.log'}
    if($WithSable){$log='outputs/sable-coexist-tests.log'}
    if($WithFanProviders){$log='outputs/fan-provider-tests.log'}
    .\gradlew.bat runGameTestServer '-Pneo_version=21.1.264' '-PpnpJar=C:/Users/Administrator/AppData/Local/Temp/opencode/pipesnphysics-3.2.1.jar' --offline --console=plain *> $log
} finally {
    if($sableAdded){Remove-Item (Join-Path 'run/mods' $sableName)}
    foreach($name in $moved){if(Test-Path (Join-Path $hold $name)){Move-Item (Join-Path $hold $name) run/mods}}
    [IO.File]::WriteAllBytes($config,$original)
    $env:JAVA_TOOL_OPTIONS=$previousOptions
}
Get-Content $log -Tail 20
