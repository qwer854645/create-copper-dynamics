param([switch]$WithSable)
$env:JAVA_HOME='C:\Program Files\Java\jdk-21'
$tempRoot='C:\Users\Administrator\AppData\Local\Temp\opencode'
$specs=@(
    @($tempRoot,'createaddition-1.7.2.jar'),
    @($tempRoot,'createdieselgenerators-1.21.1-1.3.16.jar'),
    @($tempRoot,'createliquidfuel-3.0.0-1.21.1.jar'),
    @($tempRoot,'pipesnphysics-3.2.1.jar'),
    @($tempRoot,'create_aquatic_ambitions-1.21.1-2.0.4.jar'),
    @('run/optional-mods-backup','create_connected-1.3.3-mc1.21.1.jar'),
    @('run/optional-mods-backup','CreateDragonsPlus-1.11.9.jar'),
    @('run/optional-mods-backup','DnDesires-1.21.1-2.3a-BETA.jar'),
    @('run/optional-mods-backup','garnished-2.1.9.2+1.21.1-neoforged.jar'),
    @('run/optional-mods-backup','create-shimmer-1.3.1.jar'),
    @('run/optional-mods-backup','twilightforest-1.21.1-4.8.3345-universal.jar'),
    @('run/optional-mods-backup','createnuclear-2.0.1-neoforge.jar'),
    @('run/optional-mods-backup','createnetherindustry-0.2.3.jar'),
    @('run/optional-mods-backup','create_more_catalysts-1.2.4-mc1.21.1-neoforge.jar')
)
if($WithSable){$specs+=,@($tempRoot,'sable-neoforge-1.21.1-2.0.6.jar')}
$added=@()
$log=if($WithSable){'outputs/addon-stress-sable.log'}else{'outputs/addon-stress.log'}
try {
    foreach($spec in $specs){
        $dest=Join-Path 'run/mods' $spec[1]
        if(Test-Path -LiteralPath $dest){throw "Test target already exists: $dest"}
        Copy-Item -LiteralPath (Join-Path $spec[0] $spec[1]) -Destination $dest -ErrorAction Stop
        $added+=$dest
    }
    .\gradlew.bat runGameTestServer '-Pneo_version=21.1.264' '-PpnpJar=C:/Users/Administrator/AppData/Local/Temp/opencode/pipesnphysics-3.2.1.jar' --offline --console=plain *> $log
    $result=$LASTEXITCODE
    if(!(Select-String $log -Pattern 'All \d+ required tests passed' -Quiet)){$result=1}
} finally {
    foreach($dest in $added){Remove-Item -LiteralPath $dest}
}
Select-String $log -Pattern 'All .*required tests passed|failed at|BUILD SUCCESSFUL|BUILD FAILED|ModLoadingException'
exit $result
