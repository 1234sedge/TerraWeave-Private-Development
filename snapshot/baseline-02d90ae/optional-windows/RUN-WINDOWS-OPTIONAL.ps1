[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$JdkBin,
    [Parameter(Mandatory=$true)][string]$Jna,
    [Parameter(Mandatory=$true)][string]$JnaPlatform
)
$ErrorActionPreference = 'Stop'
if ($env:OS -ne 'Windows_NT') { throw 'Windows optional checkpoint gate requires real Windows' }
$root = $PSScriptRoot
$payload = Join-Path (Split-Path -Parent $root) 'payload'
$plan = Get-Content -LiteralPath (Join-Path $root 'platform-lock.json') -Raw -Encoding UTF8 | ConvertFrom-Json
if ($plan.format -ne 'tw-optional-checkpoint-v1' -or $plan.javaMajor -ne 21) { throw 'Unrecognized optional source lock' }
function Exact-File([string]$Path,[string]$Expected) {
    if ($Expected -notmatch '^[0-9a-f]{64}$') { throw 'Invalid SHA-256 witness' }
    if ((Get-FileHash -LiteralPath $Path -Algorithm SHA256).Hash.ToLowerInvariant() -ne $Expected) {
        throw "SHA256 mismatch: $Path"
    }
}
function Locked-Inputs([string]$Base,$Rows) {
    $baseFull = [System.IO.Path]::GetFullPath($Base).TrimEnd([char[]]@([char]92,[char]47)) + [System.IO.Path]::DirectorySeparatorChar
    foreach ($r in $Rows) {
        if ($r.path -notmatch '^src/[A-Za-z0-9_./-]+\.java$' -or ($r.path.Split('/') -contains '..')) {
            throw 'Unexpected optional source path'
        }
        $p = [System.IO.Path]::GetFullPath((Join-Path $baseFull $r.path))
        if (!$p.StartsWith($baseFull,[System.StringComparison]::OrdinalIgnoreCase)) { throw 'Source path left selected source directory' }
        Exact-File $p $r.sha256
        $p
    }
}
Exact-File (Join-Path $payload 'source-lock.json') $plan.payloadSourceLockSHA
Exact-File $Jna $plan.jnaSHA
Exact-File $JnaPlatform $plan.jnaPlatformSHA
$core = @(Locked-Inputs $payload $plan.coreInputs)
$oldVerification = @(Locked-Inputs $payload $plan.oldVerificationInputs)
$windowsPlatform = @(Locked-Inputs $root $plan.platformInputs)
$windowsVerification = @(Locked-Inputs $root $plan.windowsVerificationInputs)
if ($core.Count -ne 6 -or $oldVerification.Count -ne 2 -or $windowsPlatform.Count -ne 1 -or $windowsVerification.Count -ne 3) {
    throw 'Optional source subset is not the reviewed exact 6+2+1+3 roles'
}
$javac = Join-Path $JdkBin 'javac.exe'
$java = Join-Path $JdkBin 'java.exe'
$cv = (& $javac -version 2>&1 | ForEach-Object { $_.ToString() }) -join ' '
if ($LASTEXITCODE -ne 0 -or $cv -notmatch 'javac 21(\.|\s|$)') { throw "JDK 21 required: $cv" }
$run = Join-Path $root ('repro-' + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $run | Out-Null
$cc = Join-Path $run 'classes-core'
$pc = Join-Path $run 'classes-platform'
$vc = Join-Path $run 'classes-verification'
$empty = Join-Path $run 'empty-sourcepath-and-classpath'
$gate = Join-Path $run 'gate'
New-Item -ItemType Directory -Path @($cc,$pc,$vc,$empty,$gate) | Out-Null
# The first compile is independent of any JNA, platform source or implicit source fallback.
& $javac --release 21 -encoding UTF-8 -implicit:none -sourcepath $empty -classpath $empty -d $cc @core
if($LASTEXITCODE -ne 0){throw 'pure core compile failed'}
& $javac --release 21 -encoding UTF-8 -implicit:none -sourcepath $empty -classpath "$cc;$Jna;$JnaPlatform" -d $pc @windowsPlatform
if($LASTEXITCODE -ne 0){throw 'optional platform compile failed'}
$deps = "$cc;$pc;$Jna;$JnaPlatform"
$allVerification = @($oldVerification + $windowsVerification)
& $javac --release 21 -encoding UTF-8 -implicit:none -sourcepath $empty -classpath $deps -d $vc @allVerification
if($LASTEXITCODE -ne 0){throw 'optional verification compile failed'}
function Require-Marker([string]$Log,[string]$Marker) {
    if (!(Select-String -LiteralPath $Log -SimpleMatch $Marker -Quiet)) { throw "Expected actual marker missing: $Marker" }
}
$real = Join-Path $gate 'reparse-real'
New-Item -ItemType Directory -Path $real | Out-Null
New-Item -ItemType Directory -Path (Join-Path $real 'nested') | Out-Null
New-Item -ItemType Junction -Path (Join-Path $gate 'reparse-alias') -Target $real | Out-Null
$jnaTemp = Join-Path $gate 'jna-temp'
New-Item -ItemType Directory -Path $jnaTemp | Out-Null
$log = Join-Path $run 'windows-gate.log'
& $java "-Djna.tmpdir=$jnaTemp" -cp "$deps;$vc" tw.land.WindowsCheckpointGate $gate | Tee-Object -FilePath $log
if($LASTEXITCODE -ne 0){throw 'actual Windows gate failed'}
Require-Marker $log $plan.windowsGateMarker

$proto = Join-Path $run 'protocol-green'
$nojna = Join-Path $run 'no-jna'
New-Item -ItemType Directory -Path @($proto,$nojna) | Out-Null
$temp = Join-Path $proto 'jna-temp'
New-Item -ItemType Directory -Path $temp | Out-Null
$protoLog = Join-Path $run 'protocol-green.log'
& $java "-Djna.tmpdir=$temp" -cp "$deps;$vc" tw.land.WindowsCheckpointProtocolGate green $proto | Tee-Object -FilePath $protoLog
if($LASTEXITCODE -ne 0){throw 'actual Windows green protocol gate failed'}
Require-Marker $protoLog $plan.windowsProtocolMarker
$noLog = Join-Path $run 'no-jna.log'
& $java -cp "$cc;$pc;$vc" tw.land.WindowsCheckpointProtocolGate no-jna $nojna | Tee-Object -FilePath $noLog
if($LASTEXITCODE -ne 0){throw 'actual Windows optional dependency absence gate failed'}
Require-Marker $noLog $plan.noJnaMarker
$exist = Join-Path $run 'existence-v3b'
New-Item -ItemType Directory -Path $exist | Out-Null
$temp = Join-Path $exist 'jna-temp'
New-Item -ItemType Directory -Path $temp | Out-Null
$existLog = Join-Path $run 'existence-v3b.log'
& $java "-Djna.tmpdir=$temp" -cp "$deps;$vc" tw.land.WindowsCheckpointExistenceGate $exist | Tee-Object -FilePath $existLog
if($LASTEXITCODE -ne 0){throw 'actual Windows confirmed-absence gate failed'}
Require-Marker $existLog $plan.windowsExistenceMarker
Write-Output 'OPTIONAL_WINDOWS_STANDALONE_GATES_PASSED_NOT_NEOFORGE_LOADER'
