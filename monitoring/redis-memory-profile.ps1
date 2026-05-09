param(
    [string]$RedisContainer = "chat-redis",
    [string]$OutputPath = "monitoring/redis-memory-profile.txt"
)

$ErrorActionPreference = "Stop"

$lines = @()
$lines += "# Redis Memory Profile"
$lines += "GeneratedAt=$(Get-Date -AsUTC -Format o)"
$lines += ""
$lines += "## INFO memory"
$lines += docker exec $RedisContainer redis-cli INFO memory
$lines += ""
$lines += "## Key counts by prefix"
$prefixes = @("session:*", "presence:*", "typing:*", "rate:*", "token:refresh:*", "upload:pending:*", "seq:*")
foreach ($prefix in $prefixes) {
    $count = docker exec $RedisContainer redis-cli --scan --pattern $prefix | Measure-Object | Select-Object -ExpandProperty Count
    $lines += "$prefix=$count"
}
$lines += ""
$lines += "## Top memory keys"
$keys = docker exec $RedisContainer redis-cli --scan
$sample = @()
foreach ($key in $keys) {
    if ([string]::IsNullOrWhiteSpace($key)) {
        continue
    }
    $usage = docker exec $RedisContainer redis-cli MEMORY USAGE $key
    if ($LASTEXITCODE -eq 0 -and $usage -match "^\d+$") {
        $sample += [pscustomobject]@{
            Key = $key
            Bytes = [int64]$usage
        }
    }
}
$sample |
    Sort-Object Bytes -Descending |
    Select-Object -First 50 |
    ForEach-Object { $lines += "$($_.Bytes)`t$($_.Key)" }

$fullOutputPath = Join-Path (Get-Location) $OutputPath
$lines | Set-Content -LiteralPath $fullOutputPath -Encoding UTF8
Write-Host "Wrote $fullOutputPath"
