$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
function Read-LocalSecret($prompt) {
    $secret = Read-Host $prompt -AsSecureString
    return [System.Net.NetworkCredential]::new('', $secret).Password
}
if (!$env:JWT_SECRET) {
    $key = New-Object byte[] 32
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($key)
    $rng.Dispose()
    $env:JWT_SECRET = [Convert]::ToBase64String($key)
}
if (!$env:SPRING_DATASOURCE_USERNAME) { $env:SPRING_DATASOURCE_USERNAME = 'root' }
if (!$env:SPRING_DATASOURCE_PASSWORD) { $env:SPRING_DATASOURCE_PASSWORD = Read-LocalSecret 'MySQL password (Enter if empty)' }
if (!$env:SMTP_HOST) { $env:SMTP_HOST = Read-Host 'SMTP host (e.g. smtp.gmail.com)' }
if (!$env:SMTP_USER) { $env:SMTP_USER = Read-Host 'SMTP email' }
if (!$env:SMTP_PASSWORD) { $env:SMTP_PASSWORD = Read-LocalSecret 'SMTP app password' }
$env:EUREKA_CLIENT_ENABLED = 'false'
$env:SERVER_ADDRESS = '127.0.0.1'
& .\user-service\mvnw.cmd -f .\user-service\pom.xml spring-boot:run
