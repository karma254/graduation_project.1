. "$PSScriptRoot\runtime.ps1"
Set-ProjectJava

function Stop-OwnedJava([string]$Marker) {
    $processes = Get-CimInstance Win32_Process -Filter "Name='java.exe'"
    foreach ($process in $processes) {
        if ($process.CommandLine -and $process.CommandLine.Contains($Marker)) {
            Stop-Process -Id $process.ProcessId -ErrorAction Stop
        }
    }
}

Stop-OwnedJava (Join-Path $ProjectRoot 'target\springboot-0.0.1-SNAPSHOT.jar')
Stop-OwnedJava $Neo4jHome
if (Test-LocalPort 3306) {
    $actual = [string](Invoke-ProjectSql 'SELECT @@datadir')
    $expected = [IO.Path]::GetFullPath("$RuntimeRoot\mysql-data").TrimEnd('\')
    if ([IO.Path]::GetFullPath($actual).TrimEnd('\') -eq $expected) {
        Invoke-ProjectSql 'SHUTDOWN;'
    }
}
Write-Host 'Project processes stopped. Database files were preserved.'
