[CmdletBinding(SupportsShouldProcess = $true)]
param([switch]$Apply)

$ErrorActionPreference = 'Stop'
$projectRoot = [IO.Path]::GetFullPath((Split-Path $PSScriptRoot -Parent)).TrimEnd('\')
$projectPrefix = $projectRoot + '\'

function Assert-LocalPath([string]$Path) {
    $absolute = [IO.Path]::GetFullPath($Path)
    if (!$absolute.StartsWith($projectPrefix, [StringComparison]::OrdinalIgnoreCase)) {
        throw "Refusing a path outside this project: $absolute"
    }
    $cursor = Get-Item -LiteralPath $absolute -Force
    while ($cursor -and $cursor.FullName -ne $projectRoot) {
        if ($cursor.Attributes -band [IO.FileAttributes]::ReparsePoint) {
            throw "Refusing a link or junction: $($cursor.FullName)"
        }
        if ($cursor -is [IO.FileInfo]) { $cursor = $cursor.Directory }
        else { $cursor = $cursor.Parent }
    }
    return $absolute
}

function Get-LocalFiles([string]$RelativeRoot) {
    $root = Join-Path $projectRoot $RelativeRoot
    if (!(Test-Path -LiteralPath $root -PathType Container)) { return }
    $root = Assert-LocalPath $root
    $pending = [Collections.Generic.Stack[string]]::new()
    $pending.Push($root)
    while ($pending.Count -gt 0) {
        $directory = $pending.Pop()
        foreach ($entry in @(Get-ChildItem -LiteralPath $directory -Force)) {
            if ($entry.Attributes -band [IO.FileAttributes]::ReparsePoint) { continue }
            if ($entry.PSIsContainer) { $pending.Push($entry.FullName) }
            else { $entry }
        }
    }
}

$tracked = [Collections.Generic.HashSet[string]]::new([StringComparer]::OrdinalIgnoreCase)
if (Test-Path -LiteralPath (Join-Path $projectRoot '.git')) {
    $previousEncoding = [Console]::OutputEncoding
    try {
        [Console]::OutputEncoding = [Text.UTF8Encoding]::new($false)
        $trackedPaths = @(& git -c core.quotepath=false -C $projectRoot ls-files -- '*.pdb' '*.pyc')
        if ($LASTEXITCODE -ne 0) { throw 'Could not check tracked files; nothing was removed.' }
    } finally { [Console]::OutputEncoding = $previousEncoding }
    foreach ($path in $trackedPaths) { [void]$tracked.Add($path.Replace('/', '\')) }
}

$candidates = [Collections.Generic.List[object]]::new()
foreach ($file in @(Get-LocalFiles '.runtime\mysql-8.4.9-winx64')) {
    if ($file.Extension -ne '.pdb') { continue }
    $relative = $file.FullName.Substring($projectPrefix.Length)
    if (!$tracked.Contains($relative)) {
        $candidates.Add([pscustomobject]@{ Path=$file.FullName; Category='MySQL debug symbols'; Bytes=$file.Length })
    }
}

foreach ($root in @('.venv-patchcore', 'experiments\patchcore_mvtec', 'hardware\esp32_temperature', 'scripts')) {
    foreach ($file in @(Get-LocalFiles $root)) {
        if ($file.Directory.Name -ne '__pycache__' -or
            $file.Name -notmatch '^(?<module>.+?)\.(?:cpython|pypy)-[^.]+(?:\.opt-\d+)?\.pyc$') { continue }
        $source = Join-Path $file.Directory.Parent.FullName ($Matches['module'] + '.py')
        if (!(Test-Path -LiteralPath $source -PathType Leaf)) { continue }
        if ((Get-Item -LiteralPath $source -Force).Attributes -band [IO.FileAttributes]::ReparsePoint) { continue }
        $relative = $file.FullName.Substring($projectPrefix.Length)
        if (!$tracked.Contains($relative)) {
            $candidates.Add([pscustomobject]@{ Path=$file.FullName; Category='Python bytecode with source'; Bytes=$file.Length })
        }
    }
}

$groups = @($candidates | Group-Object Category | ForEach-Object {
    [pscustomobject]@{
        Category=$_.Name
        Files=$_.Count
        Bytes=[long](($_.Group | Measure-Object Bytes -Sum).Sum)
    }
})
$removedFiles = 0
$removedBytes = [long]0
$failedFiles = 0
$emptyCacheDirectories = 0
if ($Apply -and $candidates.Count -gt 0 -and
    $PSCmdlet.ShouldProcess($projectRoot, "Remove $($candidates.Count) verified debug/cache files")) {
    $cacheDirectories = [Collections.Generic.HashSet[string]]::new([StringComparer]::OrdinalIgnoreCase)
    foreach ($candidate in $candidates) {
        # Recheck the absolute path and its ancestors immediately before each deletion.
        $path = Assert-LocalPath $candidate.Path
        try {
            $file = Get-Item -LiteralPath $path -Force
            $bytes = $file.Length
            Remove-Item -LiteralPath $path -Force
            $removedFiles++
            $removedBytes += $bytes
            if ($candidate.Category -eq 'Python bytecode with source') {
                [void]$cacheDirectories.Add((Split-Path $path -Parent))
            }
        } catch {
            $failedFiles++
            Write-Warning "Could not remove $path : $($_.Exception.Message)"
        }
    }
    foreach ($directory in $cacheDirectories) {
        $path = Assert-LocalPath $directory
        if (@(Get-ChildItem -LiteralPath $path -Force).Count -eq 0) {
            # Non-recursive removal also protects a directory that becomes nonempty.
            try { Remove-Item -LiteralPath $path -Force; $emptyCacheDirectories++ }
            catch { Write-Warning "Cache directory was retained: $path" }
        }
    }
}

[pscustomobject]@{
    Mode=$(if ($Apply) { 'Apply' } else { 'Preview; pass -Apply to clean' })
    Project=$projectRoot
    Categories=$groups
    CandidateFiles=$candidates.Count
    CandidateBytes=[long](($candidates | Measure-Object Bytes -Sum).Sum)
    RemovedFiles=$removedFiles
    RemovedBytes=$removedBytes
    EmptyCacheDirectoriesRemoved=$emptyCacheDirectories
    FailedFiles=$failedFiles
}
