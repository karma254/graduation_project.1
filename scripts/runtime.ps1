$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path $PSScriptRoot -Parent
$RuntimeRoot = Join-Path $ProjectRoot '.runtime'
$LogRoot = Join-Path $ProjectRoot 'logs'
$MySqlHome = Join-Path $RuntimeRoot 'mysql-8.4.9-winx64'
$Neo4jHome = Join-Path $RuntimeRoot 'neo4j-community-4.4.48'
$ProjectJavaTemp = Join-Path $RuntimeRoot 'java-tmp'

function Set-ProjectJava {
    $jdk = Get-ChildItem $RuntimeRoot -Directory -Filter 'jdk11*' -ErrorAction SilentlyContinue | Select-Object -First 1
    if (!$jdk) { throw 'Local Java 11 is missing. Run setup-local.cmd first.' }
    $env:JAVA_HOME = $jdk.FullName
    $env:Path = "$env:JAVA_HOME\bin;$MySqlHome\bin;$env:Path"
    $env:MAVEN_USER_HOME = Join-Path $env:USERPROFILE '.m2'
    $env:NEO4J_HOME = $Neo4jHome
    New-Item -ItemType Directory -Force $LogRoot | Out-Null
    New-Item -ItemType Directory -Force $ProjectJavaTemp | Out-Null
    $env:TEMP = $ProjectJavaTemp
    $env:TMP = $ProjectJavaTemp
}

function Initialize-ProjectSecrets {
    $existingDatabase = Test-Path (Join-Path $RuntimeRoot 'mysql-data\mysql')
    if ($env:DB_PASSWORD -and $env:NEO4J_PASSWORD -and ($existingDatabase -or $env:INITIAL_ADMIN_PASSWORD)) { return }
    $secretPath = Join-Path $RuntimeRoot 'local-secrets.ps1'
    $externalDb = $env:DB_PASSWORD
    $externalNeo = $env:NEO4J_PASSWORD
    $externalAdmin = $env:INITIAL_ADMIN_PASSWORD
    if (Test-Path $secretPath) {
        . $secretPath
        if ($externalDb) { $env:DB_PASSWORD = $externalDb }
        if ($externalNeo) { $env:NEO4J_PASSWORD = $externalNeo }
        if ($externalAdmin) { $env:INITIAL_ADMIN_PASSWORD = $externalAdmin }
    }
    if ($env:DB_PASSWORD -and $env:NEO4J_PASSWORD -and ($existingDatabase -or $env:INITIAL_ADMIN_PASSWORD)) { return }
    if ($existingDatabase) {
        throw 'Existing local database needs DB_PASSWORD and NEO4J_PASSWORD. Set them in the environment or .runtime/local-secrets.ps1.'
    }
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $dbBytes = New-Object byte[] 30
        $neoBytes = New-Object byte[] 30
        $adminBytes = New-Object byte[] 24
        $rng.GetBytes($dbBytes)
        $rng.GetBytes($neoBytes)
        $rng.GetBytes($adminBytes)
    } finally { $rng.Dispose() }
    if (!$env:DB_PASSWORD) { $env:DB_PASSWORD = [Convert]::ToBase64String($dbBytes) }
    if (!$env:NEO4J_PASSWORD) { $env:NEO4J_PASSWORD = [Convert]::ToBase64String($neoBytes) }
    if (!$env:INITIAL_ADMIN_PASSWORD) { $env:INITIAL_ADMIN_PASSWORD = [Convert]::ToBase64String($adminBytes) }
    New-Item -ItemType Directory -Force $RuntimeRoot | Out-Null
    $body = '$env:DB_PASSWORD = ''' + $env:DB_PASSWORD.Replace("'", "''") + "'`r`n" +
        '$env:NEO4J_PASSWORD = ''' + $env:NEO4J_PASSWORD.Replace("'", "''") + "'`r`n" +
        '$env:INITIAL_ADMIN_PASSWORD = ''' + $env:INITIAL_ADMIN_PASSWORD.Replace("'", "''") + "'`r`n"
    [IO.File]::WriteAllText($secretPath, $body, [Text.UTF8Encoding]::new($false))
}

function Test-LocalPort([int]$Port) {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $result = $client.BeginConnect('127.0.0.1', $Port, $null, $null)
        if (!$result.AsyncWaitHandle.WaitOne(500)) { return $false }
        $client.EndConnect($result)
        return $true
    } catch { return $false } finally { $client.Dispose() }
}

function Wait-LocalPort([int]$Port, [int]$Seconds = 90, [System.Diagnostics.Process]$Process, [string]$ErrorLog = $LogRoot) {
    $deadline = (Get-Date).AddSeconds($Seconds)
    while ((Get-Date) -lt $deadline) {
        if ($Process -and $Process.HasExited) {
            $exitCode = $Process.ExitCode
            $exitStatus = if ($null -ne $exitCode) { " (exit code $exitCode)" } else { '' }
            throw "Process exited$exitStatus before port $Port became ready. Check $ErrorLog."
        }
        if (Test-LocalPort $Port) { return }
        Start-Sleep -Seconds 1
    }
    throw "Port $Port did not become ready. Check $ErrorLog."
}

function Invoke-ProjectSql([string]$Sql, [switch]$NoPassword) {
    Initialize-ProjectSecrets
    $previousPassword = $env:MYSQL_PWD
    try {
        if ($NoPassword) { $env:MYSQL_PWD = $null } else { $env:MYSQL_PWD = $env:DB_PASSWORD }
        $result = & "$MySqlHome\bin\mysql.exe" --protocol=TCP --host=127.0.0.1 --port=3306 --user=root --connect-timeout=5 --default-character-set=utf8mb4 --batch --skip-column-names --execute=$Sql
        if ($LASTEXITCODE -ne 0) { throw 'MySQL command failed. Check the server and root password.' }
        return $result
    } finally { $env:MYSQL_PWD = $previousPassword }
}

function Invoke-ProjectSqlFile([string]$Path) {
    Initialize-ProjectSecrets
    $info = New-Object System.Diagnostics.ProcessStartInfo
    $info.FileName = Join-Path $MySqlHome 'bin\mysql.exe'
    $info.Arguments = '--protocol=TCP --host=127.0.0.1 --port=3306 --user=root --connect-timeout=5 --default-character-set=utf8mb4 --batch'
    $info.UseShellExecute = $false
    $info.CreateNoWindow = $true
    $info.RedirectStandardInput = $true
    $info.EnvironmentVariables['MYSQL_PWD'] = $env:DB_PASSWORD
    $process = [Diagnostics.Process]::Start($info)
    try {
        $bytes = [Text.Encoding]::UTF8.GetBytes([IO.File]::ReadAllText($Path, [Text.Encoding]::UTF8))
        $process.StandardInput.BaseStream.Write($bytes, 0, $bytes.Length)
        $process.StandardInput.Close()
        $process.WaitForExit()
        if ($process.ExitCode -ne 0) { throw "SQL import failed: $Path" }
    } finally { $process.Dispose() }
}
