. "$PSScriptRoot\scripts\runtime.ps1"
Set-Location $ProjectRoot
$tables = [int](Invoke-ProjectSql "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='springboot'")
if ($tables -eq 0) {
    Write-Host 'Creating the database and initial demo data...'
    $schema = (Join-Path $ProjectRoot 'db\sys_schema_complete.sql').Replace('\', '/')
    Invoke-ProjectSqlFile $schema
} else {
    Write-Host "Keeping the existing database ($tables tables)."
}

# Add missing user fields without replacing existing accounts or passwords.
$columns = [ordered]@{
    role = 'INT DEFAULT 4'; real_name = 'VARCHAR(100)'; department = 'VARCHAR(100)';
    phone = 'VARCHAR(30)'; status = 'INT DEFAULT 1';
    create_time = 'DATETIME DEFAULT CURRENT_TIMESTAMP'; update_time = 'DATETIME DEFAULT CURRENT_TIMESTAMP'
}
foreach ($column in $columns.Keys) {
    $exists = [int](Invoke-ProjectSql "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='springboot' AND table_name='tb_user' AND column_name='$column'")
    if ($exists -eq 0) {
        Invoke-ProjectSql "ALTER TABLE springboot.tb_user ADD COLUMN $column $($columns[$column]);"
        if ($column -eq 'role') {
            Invoke-ProjectSql "UPDATE springboot.tb_user SET role=1 WHERE username IN ('admin','administrator');"
        }
    }
}
$startup = (Join-Path $ProjectRoot 'db\startup_schema.sql').Replace('\', '/')
Invoke-ProjectSqlFile $startup
Write-Host 'Database initialization completed; existing records were preserved.'
