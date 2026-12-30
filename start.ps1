# Start QueryForge (Core Java + PostgreSQL SQL Interview Preparation Platform)
# Your progress is saved persistently in PostgreSQL (./data/pgdata or external PostgreSQL).

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

Write-Host "Starting QueryForge at http://localhost:8080 ..." -ForegroundColor Cyan
mvn -q compile exec:java
