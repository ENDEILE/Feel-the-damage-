# Run once after: gh auth login
# Creates a public GitHub repo and pushes the monorepo.

$ErrorActionPreference = "Stop"
Set-Location (Split-Path $PSScriptRoot -Parent)

$description = "Fabric mod that sends Minecraft damage to your Wear OS watch via Android phone"

gh repo create feel-the-damage `
    --public `
    --source=. `
    --remote=origin `
    --description $description `
    --push

Write-Host "Done. Repository URL:"
gh repo view --web 2>$null
