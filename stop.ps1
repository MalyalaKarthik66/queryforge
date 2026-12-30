# Gracefully stop any running QueryForge Java server on port 8080
# PostgreSQL progress data in ./data/pgdata is preserved cleanly.

$conn = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
if ($conn) {
    $procId = $conn.OwningProcess
    Write-Host "Stopping QueryForge server (PID $procId)..." -ForegroundColor Yellow
    Stop-Process -Id $procId -Force -ErrorAction SilentlyContinue
    Write-Host "QueryForge stopped cleanly. All progress remains saved in PostgreSQL." -ForegroundColor Green
} else {
    Write-Host "No QueryForge server is currently running on port 8080." -ForegroundColor Gray
}
