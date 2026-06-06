# Sends a sample damage payload to the mock phone server.
param(
    [string]$PhoneHost = "127.0.0.1",
    [int]$Port = 8787
)

$payload = @{
    player = "Steve"
    damage = 4.0
    baseDamage = 5.0
    blocked = $false
    sourceType = "mob"
    sourceId = "minecraft:mob"
    durationMs = 120
    timestamp = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
} | ConvertTo-Json -Compress

$response = Invoke-WebRequest -Uri "http://${PhoneHost}:${Port}/damage" `
    -Method POST `
    -ContentType "application/json" `
    -Body $payload `
    -UseBasicParsing

Write-Host "Status: $($response.StatusCode)"
Write-Host "Body: $($response.Content)"
