<#
.SYNOPSIS
    Setup script for Opcenter MCP Server - installs skills, agents, and MCP configuration to user level.

.DESCRIPTION
    This script:
    1. Creates Python virtual environment and installs dependencies
    2. Copies skills to user's ~/.claude/skills/
    3. Copies agents to user's ~/.claude/agents/
    4. Adds MCP server using 'claude mcp add' command
    5. Creates config/settings.json template if not exists

.EXAMPLE
    .\setup.ps1

.EXAMPLE
    .\setup.ps1 -SkipVenv -Force
#>

param(
    [switch]$SkipVenv,
    [switch]$SkipMcp,
    [switch]$SkipSkills,
    [switch]$SkipClaudeConfig,
    [switch]$Force
)

$ErrorActionPreference = "Stop"

# Colors for output
function Write-Step { param($msg) Write-Host "`n>> $msg" -ForegroundColor Cyan }
function Write-Success { param($msg) Write-Host "   [OK] $msg" -ForegroundColor Green }
function Write-Warn { param($msg) Write-Host "   [WARN] $msg" -ForegroundColor Yellow }
function Write-Err { param($msg) Write-Host "   [ERROR] $msg" -ForegroundColor Red }

# Paths
$ProjectRoot = $PSScriptRoot
$UserClaudeDir = Join-Path $env:USERPROFILE ".claude"
$VenvPath = Join-Path $ProjectRoot "venv"
$VenvPython = Join-Path $VenvPath "Scripts\python.exe"

# Source paths (in repo, will be pushed to git)
$SourceSkills = Join-Path $ProjectRoot "claude-config\skills"
$SourceAgents = Join-Path $ProjectRoot "claude-config\agents"

Write-Host "============================================" -ForegroundColor Magenta
Write-Host "  Opcenter MCP Server Setup" -ForegroundColor Magenta
Write-Host "============================================" -ForegroundColor Magenta
Write-Host "Project: $ProjectRoot"
Write-Host "User Claude Dir: $UserClaudeDir"

# =============================================================================
# Step 0: Run Claude Code configuration script
# =============================================================================
if (-not $SkipClaudeConfig) {
    Write-Step "Running Claude Code configuration (claudeCodeConfig.ps1)..."

    $claudeCodeConfigScript = Join-Path $ProjectRoot "claudeCodeConfig.ps1"
    if (Test-Path $claudeCodeConfigScript) {
        & $claudeCodeConfigScript
        if ($LASTEXITCODE -ne 0) {
            Write-Err "claudeCodeConfig.ps1 failed with exit code $LASTEXITCODE. Aborting setup."
            exit 1
        }
        Write-Success "claudeCodeConfig.ps1 completed successfully"
    } else {
        Write-Warn "claudeCodeConfig.ps1 not found at $claudeCodeConfigScript - skipping"
    }
} else {
    Write-Step "Skipping Claude Code configuration (-SkipClaudeConfig)"
}

# =============================================================================
# Step 1: Python Virtual Environment
# =============================================================================
if (-not $SkipVenv) {
    Write-Step "Setting up Python virtual environment..."

    if (Test-Path $VenvPath) {
        if ($Force) {
            Write-Warn "Removing existing venv..."
            Remove-Item -Recurse -Force $VenvPath
        } else {
            Write-Success "Virtual environment already exists"
        }
    }

    if (-not (Test-Path $VenvPath)) {
        Write-Host "   Creating virtual environment..."
        python -m venv $VenvPath
        if ($LASTEXITCODE -ne 0) { throw "Failed to create virtual environment" }
        Write-Success "Virtual environment created"
    }

    Write-Host "   Installing dependencies..."
    & $VenvPython -m pip install --upgrade pip -q
    & $VenvPython -m pip install -r (Join-Path $ProjectRoot "requirements.txt") -q
    if ($LASTEXITCODE -ne 0) { throw "Failed to install dependencies" }
    Write-Success "Dependencies installed"
}

# =============================================================================
# Step 2: Create user .claude directory structure
# =============================================================================
Write-Step "Setting up user Claude directories..."

$skillsDir = Join-Path $UserClaudeDir "skills"
$agentsDir = Join-Path $UserClaudeDir "agents"

if (-not (Test-Path $UserClaudeDir)) {
    New-Item -ItemType Directory -Path $UserClaudeDir | Out-Null
    Write-Success "Created $UserClaudeDir"
}

if (-not (Test-Path $skillsDir)) {
    New-Item -ItemType Directory -Path $skillsDir | Out-Null
    Write-Success "Created skills directory"
}

if (-not (Test-Path $agentsDir)) {
    New-Item -ItemType Directory -Path $agentsDir | Out-Null
    Write-Success "Created agents directory"
}

# =============================================================================
# Step 3: Copy Skills
# =============================================================================
if (-not $SkipSkills) {
    Write-Step "Installing Opcenter skills..."

    $skills = Get-ChildItem -Path $SourceSkills -Directory -ErrorAction SilentlyContinue

    if (-not $skills) {
        Write-Warn "No skills found in $SourceSkills"
    } else {
        foreach ($skill in $skills) {
            $targetSkill = Join-Path $skillsDir $skill.Name

            if (Test-Path $targetSkill) {
                if ($Force) {
                    Remove-Item -Recurse -Force $targetSkill
                } else {
                    Write-Warn "Skill '$($skill.Name)' already exists (use -Force to overwrite)"
                    continue
                }
            }

            Copy-Item -Recurse -Path $skill.FullName -Destination $targetSkill
            Write-Success "Installed skill: $($skill.Name)"
        }
    }
}

# =============================================================================
# Step 4: Copy Agents
# =============================================================================
if (-not $SkipSkills) {
    Write-Step "Installing Opcenter agents..."

    $agents = Get-ChildItem -Path $SourceAgents -File -Filter "*.md" -ErrorAction SilentlyContinue

    if (-not $agents) {
        Write-Warn "No agents found in $SourceAgents"
    } else {
        foreach ($agent in $agents) {
            $targetAgent = Join-Path $agentsDir $agent.Name

            if ((Test-Path $targetAgent) -and -not $Force) {
                Write-Warn "Agent '$($agent.BaseName)' already exists (use -Force to overwrite)"
                continue
            }

            Copy-Item -Path $agent.FullName -Destination $targetAgent -Force
            Write-Success "Installed agent: $($agent.BaseName)"
        }
    }
}

# =============================================================================
# Step 5: Configure MCP Server using Claude CLI
# =============================================================================
if (-not $SkipMcp) {
    Write-Step "Configuring MCP server..."

    # Check if claude CLI is available
    $claudeCmd = Get-Command claude -ErrorAction SilentlyContinue
    if (-not $claudeCmd) {
        Write-Err "Claude CLI not found. Please install Claude Code first."
        Write-Host "   Install from: https://claude.ai/download"
        exit 1
    }

    # Remove existing if Force
    if ($Force) {
        Write-Host "   Removing existing MCP configuration..."
        claude mcp remove opcenter-codebase -s user 2>$null
    }

    # Add MCP server to user scope
    Write-Host "   Adding opcenter-codebase MCP server..."

    # Use run_server.py directly to avoid passing -m flag which confuses claude mcp add
    $RunServerPath = Join-Path $ProjectRoot "run_server.py"

    try {
        $mcpOutput = claude mcp add opcenter-codebase -s user "$VenvPython" "$RunServerPath" 2>&1

        if ($LASTEXITCODE -eq 0) {
            Write-Success "Added opcenter-codebase to MCP configuration"
            Write-Host "   Command: $VenvPython $RunServerPath"
        } elseif ($mcpOutput -match "already exists") {
            Write-Success "opcenter-codebase already registered (use -Force to re-register)"
        } else {
            Write-Warn "MCP add failed: $mcpOutput"
            Write-Host "   Try manually: claude mcp add opcenter-codebase -s user `"$VenvPython`" `"$RunServerPath`""
        }
    } catch {
        if ($_ -match "already exists") {
            Write-Success "opcenter-codebase already registered (use -Force to re-register)"
        } else {
            Write-Err "Failed to add MCP: $_"
            Write-Host "   Try manually: claude mcp add opcenter-codebase -s user `"$VenvPython`" `"$RunServerPath`""
        }
    }
}

# =============================================================================
# Step 6: Create settings.json template if needed
# =============================================================================
Write-Step "Checking project configuration..."

$settingsPath = Join-Path $ProjectRoot "config\settings.json"
$settingsTemplatePath = Join-Path $ProjectRoot "config\settings.template.json"

if (-not (Test-Path $settingsPath)) {
    if (Test-Path $settingsTemplatePath) {
        Copy-Item $settingsTemplatePath $settingsPath
        Write-Warn "Created settings.json from template - CONFIGURE PATHS!"
    } else {
        Write-Warn "No settings.json found - create manually"
    }
} else {
    Write-Success "settings.json exists"
}

# =============================================================================
# Step 7: Create batch script and add to PATH
# =============================================================================
Write-Step "Creating batch script and adding to System PATH..."

$batchScriptPath = Join-Path $ProjectRoot "claude-op.bat"
$batchContent = '@echo off
set /p SHORTNAME=Enter your TI username (e.g., Axxxxxxx):
set USERNAME=%SHORTNAME%@ENT.TI.COM
set DIRECTORY=C:\opcenter_mcp
set /p DIRECTORY=Enter directory path [%DIRECTORY%]:
runas /netonly /user:%USERNAME% "powershell.exe -NoExit -Command Set-Location ''%DIRECTORY%''; claude"'

try {
    Set-Content -Path $batchScriptPath -Value $batchContent -Encoding ASCII -Force
    Write-Success "Created batch script: $batchScriptPath"
} catch {
    Write-Err "Failed to create batch script: $_"
}

try {
    $currentPath = [Environment]::GetEnvironmentVariable("Path", "Machine")
    if (-not ($currentPath.Split(';') -contains $ProjectRoot)) {
        $newPath = "$currentPath;$ProjectRoot"
        [Environment]::SetEnvironmentVariable("Path", $newPath, "Machine")
        Write-Success "Added $ProjectRoot to System PATH"
        Write-Warn "NOTE: You may need to restart your terminal/command prompt for PATH changes to take effect"
    } else {
        Write-Success "$ProjectRoot is already in System PATH"
    }
} catch {
    Write-Warn "Failed to add to System PATH (may require Administrator privileges)"
    Write-Warn "You can manually add this to System PATH:"
    Write-Host "      $ProjectRoot"
    Write-Warn "Then restart your terminal/command prompt"
}

# =============================================================================
# Summary
# =============================================================================
Write-Host "`n============================================" -ForegroundColor Magenta
Write-Host "  Setup Complete!" -ForegroundColor Green
Write-Host "============================================" -ForegroundColor Magenta

Write-Host "`nInstalled:" -ForegroundColor Cyan
Write-Host "  - Python venv: $VenvPath"
Write-Host "  - Skills: $skillsDir"
Write-Host "  - Agents: $agentsDir"
Write-Host "  - MCP: opcenter-codebase (user scope)"
Write-Host "  - Batch script: $ProjectRoot\claude-op.bat (added to System PATH)"

Write-Host "`nAvailable skills:" -ForegroundColor Cyan
Get-ChildItem $skillsDir -Directory -ErrorAction SilentlyContinue | ForEach-Object {
    Write-Host "  /$($_.Name)"
}

Write-Host "`nNext steps:" -ForegroundColor Yellow
Write-Host "  1. Configure config/settings.json with your paths"
Write-Host "  2. Ensure database exists at configured sqlite_path"
Write-Host "  3. Restart Claude Code (or run: claude mcp restart)"
Write-Host "  4. Run 'claude' from any directory"
Write-Host "  5. Use 'claude-op' from any CMD/PowerShell/Run dialog to launch Claude in TI context"
Write-Host "     Batch script location: $ProjectRoot\claude-op.bat"

Write-Host "`nTo verify MCP connection:" -ForegroundColor Cyan
Write-Host "  claude /mcp"
Write-Host ""
