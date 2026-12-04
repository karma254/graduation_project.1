. "$PSScriptRoot\runtime.ps1"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$downloads = Join-Path $RuntimeRoot 'downloads'
New-Item -ItemType Directory -Force $downloads | Out-Null

function Install-Archive([string]$Name, [string]$Url, [string]$ExpectedFile) {
    if (Test-Path $ExpectedFile) { return }
    $archive = Join-Path $downloads "$Name.zip"
    if (!(Test-Path $archive)) {
        Write-Host "Downloading $Name..."
        Invoke-WebRequest -UseBasicParsing -Uri $Url -OutFile "$archive.partial"
        Move-Item -LiteralPath "$archive.partial" -Destination $archive -Force
    }
    Write-Host "Extracting $Name..."
    Expand-Archive -LiteralPath $archive -DestinationPath $RuntimeRoot -Force
}

Install-Archive 'mysql' 'https://cdn.mysql.com/Downloads/MySQL-8.4/mysql-8.4.9-winx64.zip' "$MySqlHome\bin\mysqld.exe"
Install-Archive 'neo4j' 'https://dist.neo4j.org/neo4j-community-4.4.48-windows.zip?download=1' "$Neo4jHome\bin\neo4j.bat"
$jdk = Get-ChildItem $RuntimeRoot -Directory -Filter 'jdk11*' | Select-Object -First 1
if (!$jdk) {
    Install-Archive 'java' 'https://corretto.aws/downloads/resources/11.0.32.10.1/amazon-corretto-11.0.32.10.1-windows-x64-jdk.zip' "$RuntimeRoot\jdk11.0.32_10\bin\java.exe"
}
Set-ProjectJava
Write-Host 'Local components installed. Run start-local.cmd to initialize and start the project.'
