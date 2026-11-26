param([switch]$WithoutImprove)
$env:JAVA_HOME='C:\Program Files\Java\jdk-21'
$previousOptions=$env:JAVA_TOOL_OPTIONS
$env:JAVA_TOOL_OPTIONS=if($WithoutImprove){''}else{'-Dccd.improveProbe=true'}
$hold='C:\Users\Administrator\AppData\Local\Temp\opencode\improve-test-mods'
New-Item -ItemType Directory -Path $hold -Force | Out-Null
$config=Join-Path $PWD 'run/config/ccd-content.toml'
$original=[IO.File]::ReadAllBytes($config)
$moved=@()
try {
    $moved=@(Get-ChildItem run/mods -Filter '*.jar' | Where-Object {$WithoutImprove -or $_.Name -notmatch '^(createimp-|cloth-config-)'} | Select-Object -ExpandProperty Name)
    foreach($name in $moved){Move-Item (Join-Path 'run/mods' $name) $hold}
    $text=[Text.Encoding]::UTF8.GetString($original)
    $text=[regex]::Replace($text,'(?m)^(\s*\w+\s*=\s*)false\s*$','${1}true')
    [IO.File]::WriteAllText($config,$text.Replace('"AUTO"','"ENABLED"').Replace('"DISABLED"','"ENABLED"'))
    $log=if($WithoutImprove){'outputs/improve-absent-tests.log'}else{'outputs/improve-tests.log'}
    .\gradlew.bat runGameTestServer '-Pneo_version=21.1.264' '-PpnpJar=C:/Users/Administrator/AppData/Local/Temp/opencode/pipesnphysics-3.2.1.jar' --offline --console=plain *> $log
} finally {
    foreach($name in $moved){if(Test-Path (Join-Path $hold $name)){Move-Item (Join-Path $hold $name) run/mods}}
    [IO.File]::WriteAllBytes($config,$original)
    $env:JAVA_TOOL_OPTIONS=$previousOptions
}
Get-Content $log -Tail 20
