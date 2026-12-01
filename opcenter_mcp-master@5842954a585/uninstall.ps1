<#
.SYNOPSIS
    Uninstall Opcenter MCP Server from user-level Claude Code configuration.

.DESCRIPTION
    This script:
    1. Removes Opcenter skills from ~/.claude/skills/
    2. Removes Opcenter agents from ~/.claude/agents/
    3. Removes MCP server using 'claude mcp remove' command

.EXAMPLE
    .\uninstall.ps1

.EXAMPLE
    .\uninstall.ps1 -KeepMcp -RemoveVenv
#>

param(
    [switch]$KeepMcp,
    [switch]$KeepSkills,
    [switch]$RemoveVenv
)

$ErrorActionPreference = "Stop"

function Write-Step { param($msg) Write-Host "`n>> $msg" -ForegroundColor Cyan }
function Write-Success { param($msg) Write-Host "   [OK] $msg" -ForegroundColor Green }
function Write-Warn { param($msg) Write-Host "   [WARN] $msg" -ForegroundColor Yellow }

$ProjectRoot = $PSScriptRoot
$UserClaudeDir = Join-Path $env:USERPROFILE ".claude"

Write-Host "============================================" -ForegroundColor Magenta
Write-Host "  Opcenter MCP Server Uninstall" -ForegroundColor Magenta
Write-Host "============================================" -ForegroundColor Magenta

# Skills to remove
$opcenterSkills = @(
    "opcenter-research",
    "opcenter-create",
    "opcenter-analyze",
    "opcenter-cd",
    "opcenter-debug",
    "opcenter-api",
    "opcenter-plan",
    "opcenter-query"
)

# Agents to remove
$opcenterAgents = @(
    "opcenter-validator.md"
)

# =============================================================================
# Remove Skills
# =============================================================================
if (-not $KeepSkills) {
    Write-Step "Removing Opcenter skills..."

    $skillsDir = Join-Path $UserClaudeDir "skills"

    foreach ($skill in $opcenterSkills) {
        $skillPath = Join-Path $skillsDir $skill
        if (Test-Path $skillPath) {
            Remove-Item -Recurse -Force $skillPath
            Write-Success "Removed skill: $skill"
        }
    }
}

# =============================================================================
# Remove Agents
# =============================================================================
if (-not $KeepSkills) {
    Write-Step "Removing Opcenter agents..."

    $agentsDir = Join-Path $UserClaudeDir "agents"

    foreach ($agent in $opcenterAgents) {
        $agentPath = Join-Path $agentsDir $agent
        if (Test-Path $agentPath) {
            Remove-Item -Force $agentPath
            Write-Success "Removed agent: $agent"
        }
    }
}

# =============================================================================
# Remove MCP Configuration using Claude CLI
# =============================================================================
if (-not $KeepMcp) {
    Write-Step "Removing MCP configuration..."

    $claudeCmd = Get-Command claude -ErrorAction SilentlyContinue
    if ($claudeCmd) {
        try {
            claude mcp remove opcenter-codebase -s user 2>$null
            Write-Success "Removed opcenter-codebase from MCP configuration"
        } catch {
            Write-Warn "Could not remove MCP config: $_"
        }
    } else {
        Write-Warn "Claude CLI not found - MCP config may need manual removal"
    }
}

# =============================================================================
# Remove Virtual Environment (optional)
# =============================================================================
if ($RemoveVenv) {
    Write-Step "Removing virtual environment..."

    $venvPath = Join-Path $ProjectRoot "venv"
    if (Test-Path $venvPath) {
        Remove-Item -Recurse -Force $venvPath
        Write-Success "Removed virtual environment"
    }
}

# =============================================================================
# Summary
# =============================================================================
Write-Host "`n============================================" -ForegroundColor Magenta
Write-Host "  Uninstall Complete!" -ForegroundColor Green
Write-Host "============================================" -ForegroundColor Magenta

Write-Host "`nRemoved:" -ForegroundColor Cyan
if (-not $KeepSkills) { Write-Host "  - Opcenter skills" }
if (-not $KeepSkills) { Write-Host "  - Opcenter agents" }
if (-not $KeepMcp) { Write-Host "  - MCP configuration" }
if ($RemoveVenv) { Write-Host "  - Virtual environment" }

Write-Host "`nNote: Project files in $ProjectRoot were not removed." -ForegroundColor Yellow
Write-Host "Restart Claude Code to apply changes.`n"
