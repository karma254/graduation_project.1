param(
    [Parameter(Mandatory = $true)]
    [string]$TaskFile,
    [string]$Workspace = (Split-Path -Parent $PSScriptRoot),
    [string]$DshCommand = (Join-Path $env:LOCALAPPDATA 'Programs\DeepSeek Harness\resources\runtime\cli\bin\dsh.cmd')
)

# One-shot, read-only collaboration; never copy credentials into task text or logs.
$ErrorActionPreference = 'Stop'
$taskPath = (Resolve-Path -LiteralPath $TaskFile).Path
$workspacePath = (Resolve-Path -LiteralPath $Workspace).Path
if (-not (Test-Path -LiteralPath $DshCommand -PathType Leaf)) {
    throw "DSH launcher not found: $DshCommand"
}
$taskText = [IO.File]::ReadAllText($taskPath, [Text.Encoding]::UTF8)
if ([string]::IsNullOrWhiteSpace($taskText)) { throw 'Task file is empty.' }

$dshHomePath = if ($env:DSH_HOME) { $env:DSH_HOME } else { Join-Path $env:USERPROFILE '.dsh' }
$credentialPath = Join-Path $dshHomePath '.credentials.yaml'
if (-not (Test-Path -LiteralPath $credentialPath -PathType Leaf)) {
    throw 'Configure a DeepSeek API key in Harness before running this script.'
}
$patchPath = Join-Path ([IO.Path]::GetTempPath()) ('dsh-codex-' + [Guid]::NewGuid().ToString('N') + '.yml')
# JSON quoted strings are valid YAML scalars and preserve Windows paths.
$quotedCredentialPath = ConvertTo-Json -InputObject $credentialPath -Compress
$patch = "- id: credentials`n  disabled: false`n  config:`n    path: $quotedCredentialPath`n"
$previousMode = $env:DSH_PERMISSION_MODE
$previousEncoding = $OutputEncoding
$exitCode = 1
try {
    [IO.File]::WriteAllText($patchPath, $patch, [Text.UTF8Encoding]::new($false))
    $env:DSH_PERMISSION_MODE = 'read-only'
    $OutputEncoding = [Text.UTF8Encoding]::new($false)
    Push-Location -LiteralPath $workspacePath
    try {
        $taskText | & $DshCommand headless --patch $patchPath -
        $exitCode = $LASTEXITCODE
    } finally {
        Pop-Location
    }
} finally {
    $env:DSH_PERMISSION_MODE = $previousMode
    $OutputEncoding = $previousEncoding
    if (Test-Path -LiteralPath $patchPath) { Remove-Item -LiteralPath $patchPath }
}
if ($exitCode -ne 0) { throw "DSH task failed (exit code $exitCode)." }
