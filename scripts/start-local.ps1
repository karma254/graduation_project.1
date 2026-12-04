param([switch]$DependenciesOnly, [switch]$SkipBuild)
. "$PSScriptRoot\runtime.ps1"
Set-ProjectJava
Initialize-ProjectSecrets
Set-Location $ProjectRoot

# 本地演示默认启用低频模拟告警；可通过外部环境变量显式关闭。
if (!$env:SIMULATION_ENABLED) { $env:SIMULATION_ENABLED = 'true' }

if (!(Test-LocalPort 3306)) {
    $mysqlData = Join-Path $RuntimeRoot 'mysql-data'
    $mysqlTemp = Join-Path $RuntimeRoot 'mysql-tmp'
    $mysqlDefaults = Join-Path $PSScriptRoot 'mysql.ini'
    $mysqlExe = Join-Path $MySqlHome 'bin\mysqld.exe'
    New-Item -ItemType Directory -Force $mysqlTemp | Out-Null
    if (!(Test-Path "$RuntimeRoot\mysql-data\mysql")) {
        Write-Host 'Initializing the local MySQL data directory...'
        & $mysqlExe "--defaults-file=$mysqlDefaults" "--basedir=$MySqlHome" "--datadir=$mysqlData" "--tmpdir=$mysqlTemp" --initialize-insecure
        if ($LASTEXITCODE -ne 0) { throw 'MySQL initialization failed.' }
    }
    Write-Host 'Starting the local MySQL server...'
    $mysqlArgs = @("--defaults-file=`"$mysqlDefaults`"", "--basedir=`"$MySqlHome`"", "--datadir=`"$mysqlData`"", "--tmpdir=`"$mysqlTemp`"")
    $mysql = Start-Process -FilePath $mysqlExe -ArgumentList $mysqlArgs -WorkingDirectory $ProjectRoot -WindowStyle Hidden -RedirectStandardOutput "$LogRoot\mysql.out.log" -RedirectStandardError "$LogRoot\mysql.err.log" -PassThru
    Wait-LocalPort 3306 -Process $mysql -ErrorLog (Join-Path $mysqlData 'mysql-error.log')
}

# Only bootstrap a blank password on the project's own newly initialized instance.
try { Invoke-ProjectSql 'SELECT 1' | Out-Null } catch {
    if (!(Test-Path "$RuntimeRoot\mysql-data\mysql") -or (Test-Path "$RuntimeRoot\mysql-password-ready")) { throw }
    $dataDir = Invoke-ProjectSql 'SELECT @@datadir' -NoPassword
    $expected = [IO.Path]::GetFullPath("$RuntimeRoot\mysql-data").TrimEnd('\')
    if ([IO.Path]::GetFullPath([string]$dataDir).TrimEnd('\') -ne $expected) { throw 'Refusing to change another MySQL instance.' }
    Invoke-ProjectSql "ALTER USER 'root'@'localhost' IDENTIFIED BY '$env:DB_PASSWORD';" -NoPassword
}
New-Item -ItemType File -Force "$RuntimeRoot\mysql-password-ready" | Out-Null
& "$ProjectRoot\init_db.ps1"

if (!(Test-LocalPort 7687)) {
    if (!(Test-Path "$Neo4jHome\data\dbms\auth.ini") -and !(Test-Path "$Neo4jHome\data\databases\system")) {
        & "$Neo4jHome\bin\neo4j-admin.bat" set-initial-password $env:NEO4J_PASSWORD
        if ($LASTEXITCODE -ne 0) { throw 'Neo4j password setup failed.' }
    }
    Write-Host 'Starting the local Neo4j server...'
    $neo4jArgs = @('-Xms256m', '-Xmx512m', '-Dfile.encoding=UTF-8', "`"-Djava.io.tmpdir=$ProjectJavaTemp`"", "`"-Djna.tmpdir=$ProjectJavaTemp`"", '-cp', "`"$Neo4jHome\lib\*`"", 'org.neo4j.server.CommunityEntryPoint', "--home-dir=`"$Neo4jHome`"", "--config-dir=`"$ProjectRoot\scripts\neo4j`"")
    $neo4j = Start-Process -FilePath "$env:JAVA_HOME\bin\java.exe" -ArgumentList $neo4jArgs -WorkingDirectory $ProjectRoot -WindowStyle Hidden -RedirectStandardOutput "$LogRoot\neo4j.out.log" -RedirectStandardError "$LogRoot\neo4j.err.log" -PassThru
    Wait-LocalPort 7687 -Process $neo4j -ErrorLog "$LogRoot\neo4j.err.log"
    Wait-LocalPort 7474 -Process $neo4j -ErrorLog "$LogRoot\neo4j.err.log"
}

$credentials = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes("neo4j:$env:NEO4J_PASSWORD"))
$graph = Invoke-RestMethod -Uri 'http://localhost:7474/db/neo4j/tx/commit' -Method Post -Headers @{Authorization="Basic $credentials"} -ContentType 'application/json' -Body '{"statements":[{"statement":"RETURN 1"}]}'
if ($graph.errors.Count -gt 0) { throw 'Neo4j authentication/query check failed.' }
if ($DependenciesOnly) { Write-Host 'MySQL and Neo4j are ready. You can now start the application in IDEA.'; return }
if (Test-LocalPort 9636) { throw 'Port 9636 is already in use. The existing application was left running.' }

if (!$SkipBuild) {
    & "$ProjectRoot\mvnw.cmd" -B package
    if ($LASTEXITCODE -ne 0) { throw 'Build or tests failed. Application was not started.' }
}
$jar = Join-Path $ProjectRoot 'target\springboot-0.0.1-SNAPSHOT.jar'
if (!(Test-Path $jar)) { throw 'Application jar is missing. Run without -SkipBuild.' }
$appArgs = @('-Xms256m', '-Xmx768m', '-Dfile.encoding=UTF-8', "`"-Djava.io.tmpdir=$ProjectJavaTemp`"", "`"-Djna.tmpdir=$ProjectJavaTemp`"", '-jar', "`"$jar`"")
$app = Start-Process -FilePath "$env:JAVA_HOME\bin\java.exe" -ArgumentList $appArgs -WorkingDirectory $ProjectRoot -WindowStyle Hidden -RedirectStandardOutput "$LogRoot\app.out.log" -RedirectStandardError "$LogRoot\app.err.log" -PassThru
$app.Id | Set-Content "$RuntimeRoot\app.pid"
Wait-LocalPort 9636 120 -Process $app -ErrorLog "$LogRoot\app.err.log"
$response = Invoke-WebRequest -UseBasicParsing 'http://localhost:9636/'
if ($response.StatusCode -ne 200) { throw 'Application HTTP check failed.' }
Write-Host 'Application ready: http://localhost:9636/'
Write-Host 'Initial admin: admin (password from INITIAL_ADMIN_PASSWORD or .runtime/local-secrets.ps1 on a fresh database)'
