[CmdletBinding()]
param([Parameter(Mandatory=$true)][string]$Jdk,[Parameter(Mandatory=$true)][string]$GradleBat,[Parameter(Mandatory=$true)][string]$MappedArtifactDirectory)
$ErrorActionPreference='Stop'
$root=$PSScriptRoot
if((Split-Path -Leaf $root) -ne 'q1'){throw 'Only use the baseline q1 subproject'}
if(!(Test-Path -LiteralPath (Join-Path $root 'README-Q1.md')) -or !(Test-Path -LiteralPath (Join-Path $root 'src/main/resources/META-INF/terraweave-q1-source-lock.json'))){throw 'Not a Q1 project'}
$env:JAVA_HOME=$Jdk
$locked=Get-Content -LiteralPath (Join-Path $root 'src/main/resources/META-INF/terraweave-q1-source-lock.json') -Raw | ConvertFrom-Json
$coreRoot=(Resolve-Path -LiteralPath (Join-Path $root '../payload/src/core')).Path
foreach($p in $locked.core_sources.PSObject.Properties){$f=Join-Path $coreRoot $p.Name;if((Get-FileHash -LiteralPath $f).Hash.ToLowerInvariant() -ne $p.Value){throw "Core source mismatch: $($p.Name)"}}
& $GradleBat -p $root --offline --no-daemon --max-workers=2 --console=plain clean
if($LASTEXITCODE -ne 0){throw 'Offline clean failed'}
$expected=@{
    'neoforge-21.1.268-minecraft-merged.jar'='F920AC29C36E6D8F6E2C7EDFFDB340CBE91CD4D892D8D14EAF53494672AFEC9E'
    'neoforge-21.1.268-minecraft-resources-aka-client-extra.jar'='8E9CF6F4B6EAFB1C6BF745A67A61DD1736F31865CAD409E5B2BEC918667DAB5E'
    'neoforge-21.1.268-minecraft-sources.jar'='3E41D1041CF3220B631B6459EDE67FC911443F46A5B2C1EF7193FABCAC51B5E4'
    'neoforge-21.1.268-minecraft.jar'='CC662C36703B9E0D505C7B40E85350489B6618D17D6A106E164564861DA17F2E'
}
$dest=Join-Path $root 'build/moddev/artifacts'
New-Item -ItemType Directory -Path $dest -Force | Out-Null
foreach($name in $expected.Keys){$source=Join-Path $MappedArtifactDirectory $name;$target=Join-Path $dest $name;if((Get-FileHash -LiteralPath $source).Hash -ne $expected[$name]){throw "Mapped dependency mismatch: $name"};Copy-Item -LiteralPath $source -Destination $target;if((Get-FileHash -LiteralPath $target).Hash -ne $expected[$name]){throw "Mapped copy mismatch: $name"}}
& $GradleBat -p $root --offline --no-daemon --max-workers=2 --console=plain assemble -x createMinecraftArtifacts
if($LASTEXITCODE -ne 0){throw 'Offline Q1 assemble failed; do not download or run Minecraft'}
Get-ChildItem -LiteralPath (Join-Path $root 'build/libs') -File | Get-FileHash
