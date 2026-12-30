param(
    [string]$MysqlHost = "localhost",
    [int]$MysqlPort = 3306,
    [string]$MysqlUsername = "root",
    [string]$MysqlPassword,
    [string]$JwtSecret = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(48)),
    [string]$AdminEmail,
    [string]$AdminPassword
)

$ErrorActionPreference = "Stop"

if (-not $MysqlUsername) { $MysqlUsername = "root" }
if (-not $MysqlPassword) {
    $secureMysqlPassword = Read-Host "MySQL password" -AsSecureString
    $MysqlPassword = [System.Net.NetworkCredential]::new('', $secureMysqlPassword).Password
}
if ($JwtSecret.Length -lt 32) { throw "JWT secret must contain at least 32 characters." }

$envVars = @{
    MYSQL_USERNAME = $MysqlUsername
    MYSQL_PASSWORD = $MysqlPassword
    JWT_SECRET = $JwtSecret
    SMTP_HOST = ""
    MAIL_ENABLED = "false"
    AUTH_DB_URL = "jdbc:mysql://${MysqlHost}:${MysqlPort}/smartassess_auth?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
    QUESTION_DB_URL = "jdbc:mysql://${MysqlHost}:${MysqlPort}/smartassess_questions?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
    EXAM_DB_URL = "jdbc:mysql://${MysqlHost}:${MysqlPort}/smartassess_exams?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
    ASSESSMENT_DB_URL = "jdbc:mysql://${MysqlHost}:${MysqlPort}/smartassess_assessment?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
    RESULT_DB_URL = "jdbc:mysql://${MysqlHost}:${MysqlPort}/smartassess_results?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
    NOTIFICATION_DB_URL = "jdbc:mysql://${MysqlHost}:${MysqlPort}/smartassess_notifications?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
}

if ($AdminEmail) { $envVars.APP_BOOTSTRAP_ADMIN_EMAIL = $AdminEmail }
if ($AdminPassword) { $envVars.APP_BOOTSTRAP_ADMIN_PASSWORD = $AdminPassword }

foreach ($name in $envVars.Keys) { [Environment]::SetEnvironmentVariable($name, $envVars[$name], "Process") }

$root = $PSScriptRoot
$services = @(
    @{ Name = "api-gateway"; Port = 8080 },
    @{ Name = "auth-service"; Port = 8081 },
    @{ Name = "question-service"; Port = 8082 },
    @{ Name = "exam-service"; Port = 8083 },
    @{ Name = "assessment-service"; Port = 8084 },
    @{ Name = "result-service"; Port = 8085 },
    @{ Name = "notification-service"; Port = 8086 }
)

Write-Host "Starting SmartAssess backend services..."
foreach ($service in $services) {
    $path = Join-Path $root "backend/$($service.Name)"
    Start-Process powershell -ArgumentList @("-NoExit", "-Command", "Set-Location '$path'; mvn spring-boot:run")
}

Start-Process powershell -ArgumentList @("-NoExit", "-Command", "Set-Location '$root/frontend'; npm run dev -- --host=127.0.0.1 --port=5173")

Write-Host "Backend services are starting at http://localhost:8080"
Write-Host "Frontend is starting at http://127.0.0.1:5173"
