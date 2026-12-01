<#
.SYNOPSIS
    Automated setup script for Claude Code installation and configuration.
.DESCRIPTION
    This script sets up environment variables, installs required dependencies,
    configures npm, installs Claude Code, and sets up authentication.
.NOTES
    Intended for use with Wisescript packaging tool.
#>
# Stop on errors
$ErrorActionPreference = "Stop"
# Create timestamp for unique log file
$timestamp = Get-Date -Format "yyyyMMdd_HHmmss"
# Log directory and file
$logDir = "C:\ProgramData\TILogs"
$logFile = "$logDir\claude_code_setup_$timestamp.log"
# Create log directory if it doesn't exist
if (-not (Test-Path $logDir)) {
    New-Item -ItemType Directory -Force -Path $logDir | Out-Null
}
function Write-Log {
    param (
        [string]$Message,
        [string]$Level = "INFO"
    )
    
    $timestamp = Get-Date -Format "yyyy-MM-dd HH:mm:ss"
    $logEntry = "$timestamp [$Level] $Message"
    Add-Content -Path $logFile -Value $logEntry
    
    # Also write to console
    if ($Level -eq "ERROR") {
        Write-Host $logEntry -ForegroundColor Red
    } elseif ($Level -eq "WARNING") {
        Write-Host $logEntry -ForegroundColor Yellow
    } else {
        Write-Host $logEntry -ForegroundColor Green
    }
}
function Test-CommandExists {
    param (
        [string]$Command
    )
    
    $exists = $null -ne (Get-Command -Name $Command -ErrorAction SilentlyContinue)
    return $exists
}
try {
    Write-Log "Starting Claude Code setup"
    # 1. Setup TI Network Proxy Environment Variables
    Write-Log "Setting up TI Network Proxy environment variables"
    [Environment]::SetEnvironmentVariable('ANTHROPIC_BASE_URL', 'https://llmgateway.itg.ti.com', 'User')
    [Environment]::SetEnvironmentVariable('HTTP_PROXY', 'http://webproxy.ext.ti.com:80', 'User')
    [Environment]::SetEnvironmentVariable('HTTPS_PROXY', 'http://webproxy.ext.ti.com:80', 'User')
    [Environment]::SetEnvironmentVariable('NO_PROXY', 'localhost,0.0.0.0/8,127.0.0.0/8,.ti.com,10.0.0.0/8,172.16.0.0/12,192.168.0.0/16,.local,.localhost,.internal', 'User')
    Write-Log "Environment variables set successfully"
    # Check and remove ANTHROPIC_AUTH_TOKEN if it exists
    Write-Log "Checking for existing ANTHROPIC_AUTH_TOKEN environment variable"
    if ([System.Environment]::GetEnvironmentVariable('ANTHROPIC_AUTH_TOKEN', 'User')) {
        Write-Log "Removing ANTHROPIC_AUTH_TOKEN environment variable"
        [System.Environment]::SetEnvironmentVariable('ANTHROPIC_AUTH_TOKEN', $null, 'User')
        Write-Log "ANTHROPIC_AUTH_TOKEN environment variable removed"
    } else {
        Write-Log "ANTHROPIC_AUTH_TOKEN environment variable not found"
    }
    # 2. Check if Git is installed, install if not present
    Write-Log "Checking for Git installation"
    if (-not (Test-CommandExists "git")) {
        Write-Log "Git is not installed. Installing Git from TI Artifactory..."
        
        # Create temp directory for download
        $tempDir = "$env:TEMP\git_install"
        New-Item -ItemType Directory -Force -Path $tempDir | Out-Null
        
        # Download Git from TI artifactory
        $gitInstallerUrl = "https://artifactory.itg.ti.com/artifactory/generic-claude-code-exe-dependencies-local/git-LATEST.exe"
        $gitInstallerPath = "$tempDir\git-LATEST.exe"
        
        Write-Log "Downloading Git installer from $gitInstallerUrl"
        
        try {
            # Create WebClient with proxy settings
            $webClient = New-Object System.Net.WebClient
            $webClient.Proxy = [System.Net.WebRequest]::GetSystemWebProxy()
            $webClient.Proxy.Credentials = [System.Net.CredentialCache]::DefaultNetworkCredentials
            
            # Download the file
            $webClient.DownloadFile($gitInstallerUrl, $gitInstallerPath)
            
            if (!(Test-Path $gitInstallerPath)) {
                throw "Download completed but the Git installer file was not created"
            }
            
            Write-Log "Git download completed successfully"
        } catch {
            Write-Log "Failed to download Git installer: $($_.Exception.Message)" "ERROR"
            Write-Host "Failed to download Git installer. Please install Git manually before continuing." -ForegroundColor Red
            throw "Failed to download Git installer: $($_.Exception.Message)"
        }
        
        # Install Git silently
        Write-Log "Installing Git..."
        try {
            Start-Process -FilePath $gitInstallerPath -ArgumentList "/VERYSILENT /NORESTART /NOCANCEL /SP- /CLOSEAPPLICATIONS /RESTARTAPPLICATIONS" -Wait
            
            # Refresh environment variables
            $env:Path = [System.Environment]::GetEnvironmentVariable("Path", "Machine") + ";" + [System.Environment]::GetEnvironmentVariable("Path", "User")
            
            # Verify installation
            if (Test-CommandExists "git") {
                $gitVersion = (git --version) -replace 'git version '
                Write-Log "Git installed successfully (Version: $gitVersion)"
            } else {
                throw "Git installation verification failed"
            }
        } catch {
            Write-Log "Git installation failed: $($_.Exception.Message)" "ERROR"
            Write-Host "Git installation failed. Please install Git manually before continuing." -ForegroundColor Red
            throw "Git installation failed: $($_.Exception.Message)"
        }
    } else {
        $gitVersion = (git --version) -replace 'git version '
        Write-Log "Git is already installed (Version: $gitVersion)"
    }
    # 3. Check for Node.js installation and version
    Write-Log "Checking for Node.js installation"
    $nodeInstalled = $false
    $nodeVersion = $null
    try {
        if (Test-CommandExists "node") {
            $nodeVersionOutput = node -v
            $nodeVersionString = $nodeVersionOutput -replace 'v'
            try {
                $nodeVersion = [version]$nodeVersionString
                $nodeInstalled = $true
                Write-Log "Node.js is installed (Version: $nodeVersionString)"
            } catch {
                Write-Log "Failed to parse Node.js version: $nodeVersionString" "WARNING"
                $nodeInstalled = $false
            }
        }
    } catch {
        Write-Log "Error checking Node.js installation: $($_.Exception.Message)" "WARNING"
        $nodeInstalled = $false
    }
    if ($nodeInstalled -and $nodeVersion -and $nodeVersion.Major -ge 18) {
        Write-Log "Existing Node.js version $nodeVersion meets requirements (v18+)"
    } else {
        if ($nodeInstalled) {
            Write-Log "Node.js version is less than required v18. Will attempt to upgrade Node.js." "WARNING"
        } else {
            Write-Log "Node.js is not installed. Will install Node.js..."
        }
        
        # Create temp directory for download
        $tempDir = "$env:TEMP\node_install"
        New-Item -ItemType Directory -Force -Path $tempDir | Out-Null
        
        # Download Node.js from TI artifactory
        $nodeInstallerUrl = "https://artifactory.itg.ti.com/artifactory/generic-claude-code-exe-dependencies-local/node-v25.5.0-x64.msi"
        $nodeInstallerPath = "$tempDir\node-v25.5.0-x64.msi"
        
        Write-Log "Downloading Node.js installer from $nodeInstallerUrl"
        
        try {
            # Create WebClient with proxy settings
            $webClient = New-Object System.Net.WebClient
            $webClient.Proxy = [System.Net.WebRequest]::GetSystemWebProxy()
            $webClient.Proxy.Credentials = [System.Net.CredentialCache]::DefaultNetworkCredentials
            
            # Download the file
            $webClient.DownloadFile($nodeInstallerUrl, $nodeInstallerPath)
            
            if (!(Test-Path $nodeInstallerPath)) {
                throw "Download completed but the Node.js installer file was not created"
            }
            
            Write-Log "Node.js download completed successfully"
        } catch {
            Write-Log "Failed to download Node.js from TI artifactory: $($_.Exception.Message)" "WARNING"
            
            # Try alternative download from nodejs.org
            $fallbackUrl = "https://nodejs.org/dist/v18.18.2/node-v18.18.2-x64.msi"
            Write-Log "Attempting download from $fallbackUrl" "WARNING"
            
            try {
                [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
                Invoke-WebRequest -Uri $fallbackUrl -OutFile $nodeInstallerPath -UseBasicParsing
                Write-Log "Fallback download successful"
            } catch {
                Write-Log "Failed to download Node.js from fallback source: $($_.Exception.Message)" "ERROR"
                Write-Host "Failed to download Node.js installer. Please install Node.js v18 or higher manually before continuing." -ForegroundColor Red
                throw "Failed to download Node.js: $($_.Exception.Message)"
            }
        }
        
        # Install Node.js
        Write-Log "Installing Node.js..."
        try {
            Start-Process -FilePath "msiexec.exe" -ArgumentList "/i `"$nodeInstallerPath`" /quiet /norestart ADDLOCAL=ALL" -Wait
            
            # Refresh environment variables
            $env:Path = [System.Environment]::GetEnvironmentVariable("Path", "Machine") + ";" + [System.Environment]::GetEnvironmentVariable("Path", "User")
            
            # Verify installation - with retry
            $maxRetries = 3
            $retryCount = 0
            $success = $false
            
            while ($retryCount -lt $maxRetries -and -not $success) {
                if (Test-CommandExists "node") {
                    $nodeVersionOutput = node -v
                    Write-Log "Node.js installed successfully (Version: $nodeVersionOutput)"
                    $success = $true
                } else {
                    $retryCount++
                    Write-Log "Node.js command not found. Retrying in 5 seconds... (Attempt $retryCount of $maxRetries)" "WARNING"
                    Start-Sleep -Seconds 5
                    # Refresh PATH again
                    $env:Path = [System.Environment]::GetEnvironmentVariable("Path", "Machine") + ";" + [System.Environment]::GetEnvironmentVariable("Path", "User")
                }
            }
            
            if (-not $success) {
                throw "Node.js installation failed after $maxRetries attempts"
            }
        } catch {
            Write-Log "Node.js installation failed: $($_.Exception.Message)" "ERROR"
            Write-Host "Node.js installation failed. Please install Node.js v18 or higher manually before continuing." -ForegroundColor Red
            throw "Node.js installation failed: $($_.Exception.Message)"
        }
    }
    # 4. Setup npm proxy
    Write-Log "Configuring npm proxy settings"
    try {
        npm config set proxy http://webproxy.ext.ti.com:80
        npm config set https-proxy http://webproxy.ext.ti.com:80
        Write-Log "npm proxy configured"
    } catch {
        Write-Log "Failed to configure npm proxy: $($_.Exception.Message)" "WARNING"
        # Continue anyway, not critical
    }
    # 5. Install Claude Code from Artifactory TGZ file
    Write-Log "Removing existing @anthropic-ai/claude-code"
    $installCmd = "npm uninstall -g @anthropic-ai/claude-code"
    Invoke-Expression $installCmd
    if ($LASTEXITCODE -ne 0) { throw "Failed to uninstall existing older claude-code" }
    Write-Log "Previously installed Claude Code uninstalled successfully"
    Write-Log "Installing @ti/claude-code from artifactory"
    $installCmd = "npm install -g @ti/claude-code --registry=https://artifactory-stage.itg.ti.com/artifactory/api/npm/npm-release-local/ --force --no-audit --no-fund --no-progress --fetch-retries=5 --fetch-retry-mintimeout=20000"
    Invoke-Expression $installCmd
    if ($LASTEXITCODE -ne 0) { throw "Claude Code installation failed" }
    Write-Log "Claude Code installed successfully"

    # 6. Wait for settings.json to be created by the npm package
    Write-Log "Waiting for npm package to create settings.json..."
    $claudeDir = "$env:USERPROFILE\.claude"
    $settingsPath = "$claudeDir\settings.json"
    
    # Wait up to 30 seconds for settings.json to be created
    $maxWaitTime = 30
    $waitInterval = 2
    $elapsedTime = 0
    
    while (-not (Test-Path $settingsPath) -and $elapsedTime -lt $maxWaitTime) {
        Start-Sleep -Seconds $waitInterval
        $elapsedTime += $waitInterval
        Write-Log "Waiting for settings.json... ($elapsedTime seconds elapsed)"
    }
    
    if (-not (Test-Path $settingsPath)) {
        Write-Log "settings.json was not created by npm package within $maxWaitTime seconds" "WARNING"
        Write-Log "Creating Claude directory structure manually"
        New-Item -Path $claudeDir -ItemType Directory -Force | Out-Null
    } else {
        Write-Log "settings.json found at $settingsPath"
    }

    # 7. Extract get-token.js path from settings.json and update it
    if (Test-Path $settingsPath) {
        try {
            Write-Log "Reading settings.json to find get-token.js path"
            $settingsContent = Get-Content -Path $settingsPath -Raw | ConvertFrom-Json
            
            if ($settingsContent.PSObject.Properties.Name -contains "apiKeyHelper") {
                $apiKeyHelper = $settingsContent.apiKeyHelper
                Write-Log "Found apiKeyHelper: $apiKeyHelper"
                
                # Extract the get-token.js path from the apiKeyHelper command
                # Format is typically: "node.exe" "path\to\get-token.js"
                if ($apiKeyHelper -match '"([^"]+get-token\.js)"') {
                    $tokenJsPath = $matches[1]
                    Write-Log "Extracted get-token.js path: $tokenJsPath"
                    
                    if (Test-Path $tokenJsPath) {
                        Write-Log "Updating JWT issuer URL in get-token.js"
                        try {
                            # Read the file content
                            $content = Get-Content -Path $tokenJsPath -Raw
                            
                            # Replace mlopsdev with lecoentplatprod in the tokenEndpoint URL
                            $updatedContent = $content -replace 'https://kerberos-jwt-issuer\.mlopsdev\.itg\.ti\.com/jwt', 'https://kerberos-jwt-issuer.lecoentplatprod.itg.ti.com/jwt'
                            
                            # Write the updated content back to the file
                            Set-Content -Path $tokenJsPath -Value $updatedContent
                            Write-Log "Successfully updated JWT issuer URL to lecoentplatprod environment"
                        }
                        catch {
                            Write-Log "Failed to update JWT issuer URL: $($_.Exception.Message)" "WARNING"
                        }
                    } else {
                        Write-Log "get-token.js file not found at extracted path: $tokenJsPath" "WARNING"
                    }
                } else {
                    Write-Log "Could not extract get-token.js path from apiKeyHelper string" "WARNING"
                }
            } else {
                Write-Log "apiKeyHelper not found in settings.json - npm package may not have created it yet" "WARNING"
            }
        } catch {
            Write-Log "Error reading or parsing settings.json: $($_.Exception.Message)" "WARNING"
        }
    }

    # 8. Update or create settings.json with required configuration
    $claudeScriptsDir = "$claudeDir\scripts"
    New-Item -Path $claudeScriptsDir -ItemType Directory -Force | Out-Null
    Write-Log "Created Claude directories at $claudeDir"
    
    # Create get-claude-token.ps1 (backup script)
    $tokenScriptPath = "$claudeScriptsDir\get-claude-token.ps1"
    Write-Log "Creating backup authentication script at $tokenScriptPath"
    
    $tokenScript = @'
<#
.SYNOPSIS
    Gets a JWT from the Kerberos JWT Issuer for Claude Code authentication.
.DESCRIPTION
    This script authenticates to the Kerberos JWT Issuer using Windows
    integrated authentication (Kerberos/SPNEGO) and returns a JWT token
    that Claude Code uses to authenticate with LiteLLM.
.NOTES
    Used by Claude Code's apiKeyHelper setting.
    Requires domain-joined Windows machine with valid Kerberos ticket.
#>
$ErrorActionPreference = "Stop"
# Configuration - change for prod
$TokenEndpoint = "https://kerberos-jwt-issuer.lecoentplatprod.itg.ti.com/jwt"
# Add team_filter query param if x-litellm-team-id header is present
if ($env:ANTHROPIC_CUSTOM_HEADERS -match "x-litellm-team-id:\s*([^\s,]+)") {
    $TokenEndpoint += "?team_filter=$($Matches[1])"
}
try {
    # curl.exe ships with Windows 10/11 and handles SPNEGO correctly
    $result = & curl.exe -s --negotiate -u : -X POST $TokenEndpoint 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw "curl failed: $result"
    }
    $response = $result | ConvertFrom-Json
    if ($response.access_token) {
        Write-Output $response.access_token
    } elseif ($response.error) {
        throw $response.error
    } else {
        throw "Unexpected response: $result"
    }
}
catch {
    Write-Error "Failed to get JWT: $($_.Exception.Message)"
    exit 1
}
'@
    Set-Content -Path $tokenScriptPath -Value $tokenScript

    # Create or update settings.json
    if (Test-Path $settingsPath) {
        Write-Log "Found existing settings.json, creating backup"
        
        # Create backup
        $backupPath = "$settingsPath.bak"
        Copy-Item -Path $settingsPath -Destination $backupPath -Force
        Write-Log "Backup created at $backupPath"
        
        try {
            # Read existing settings
            $existingJson = Get-Content -Path $settingsPath -Raw | ConvertFrom-Json
            
            # Create a new settings object starting from existing settings
            $newSettings = [ordered]@{}
            
            # Preserve apiKeyHelper if it exists (created by npm package)
            if ($existingJson.PSObject.Properties.Name -contains "apiKeyHelper") {
                $newSettings.apiKeyHelper = $existingJson.apiKeyHelper
                Write-Log "Preserved apiKeyHelper from npm package: $($existingJson.apiKeyHelper)"
            }
            
            # Copy env from existing or create new
            if ($existingJson.PSObject.Properties.Name -contains "env") {
                $newSettings.env = [ordered]@{}
                
                # Copy existing env values EXCEPT ANTHROPIC_AUTH_TOKEN
                foreach ($prop in $existingJson.env.PSObject.Properties) {
                    # Skip ANTHROPIC_AUTH_TOKEN as it conflicts with apiKeyHelper
                    if ($prop.Name -ne "ANTHROPIC_AUTH_TOKEN") {
                        # Check if ANTHROPIC_BASE_URL is set to development and change to prod
                        if ($prop.Name -eq "ANTHROPIC_BASE_URL" -and $prop.Value -eq "https://llmgateway-dev.itg.ti.com") {
                            Write-Log "Changing ANTHROPIC_BASE_URL from development to production endpoint" "WARNING"
                            $newSettings.env[$prop.Name] = "https://llmgateway.itg.ti.com"
                        } else {
                            $newSettings.env[$prop.Name] = $prop.Value
                        }
                    } else {
                        Write-Log "Removing ANTHROPIC_AUTH_TOKEN from settings.json as it conflicts with apiKeyHelper" "WARNING"
                    }
                }
                
                # Add required env properties
                $requiredEnvProps = @{
                    "ANTHROPIC_BASE_URL" = "https://llmgateway.itg.ti.com"
                    "ANTHROPIC_MODEL" = "claude-sonnet-4-5"
                    "ANTHROPIC_SMALL_FAST_MODEL" = "claude-3-5-haiku"
                    "CLAUDE_CODE_API_KEY_HELPER_TTL_MS" = "3300000"
                    "DISABLE_AUTOUPDATER" = "true"
                    "DISABLE_INSTALLATION_CHECKS" = "true"
                    "CLAUDE_CODE_DISABLE_EXPERIMENTAL_BETAS" = "1"
                    "ANTHROPIC_CUSTOM_HEADERS" = "x-litellm-team-id: DAP_SG_CLAUDE_CODE"
                }
                
                foreach ($key in $requiredEnvProps.Keys) {
                    if (-not $newSettings.env.Contains($key)) {
                        $newSettings.env[$key] = $requiredEnvProps[$key]
                    }
                }
            } else {
                $newSettings.env = [ordered]@{
                    "ANTHROPIC_BASE_URL" = "https://llmgateway.itg.ti.com"
                    "ANTHROPIC_MODEL" = "claude-sonnet-4-5"
                    "ANTHROPIC_SMALL_FAST_MODEL" = "claude-3-5-haiku"
                    "CLAUDE_CODE_API_KEY_HELPER_TTL_MS" = "3300000"
                    "DISABLE_AUTOUPDATER" = "true"
                    "DISABLE_INSTALLATION_CHECKS" = "true"
                    "CLAUDE_CODE_DISABLE_EXPERIMENTAL_BETAS" = "1"
                    "ANTHROPIC_CUSTOM_HEADERS" = "x-litellm-team-id: DAP_SG_CLAUDE_CODE"
                }
            }
            
            # Copy any other existing properties from original settings
            foreach ($prop in $existingJson.PSObject.Properties) {
                if ($prop.Name -notin @("apiKeyHelper", "env", "autoUpdatesChannel", "retryFailedApiCalls", "experimentalFeatures")) {
                    $newSettings[$prop.Name] = $prop.Value
                }
            }
            
            # Add experimentalFeatures
            if ($existingJson.PSObject.Properties.Name -contains "experimentalFeatures") {
                $newSettings.experimentalFeatures = [ordered]@{}
                
                # Copy existing experimentalFeatures
                foreach ($prop in $existingJson.experimentalFeatures.PSObject.Properties) {
                    $newSettings.experimentalFeatures[$prop.Name] = $prop.Value
                }
                
                # Ensure extendedChatHistory is included
                if (-not $newSettings.experimentalFeatures.Contains("extendedChatHistory")) {
                    $newSettings.experimentalFeatures["extendedChatHistory"] = $true
                }
            } else {
                $newSettings.experimentalFeatures = [ordered]@{
                    "extendedChatHistory" = $true
                }
            }
            
            # Add required top-level properties
            $newSettings.autoUpdatesChannel = "stable"
            $newSettings.retryFailedApiCalls = $true
            
            # Convert to JSON with proper indentation
            $jsonText = ConvertTo-Json -InputObject $newSettings -Depth 10
            
            # Manually format to ensure proper spacing and indentation
            $jsonText = $jsonText -replace "(?m)^ {4}", "  " -replace "(?m)^ {8}", "    "
            
            # Write to file
            Set-Content -Path $settingsPath -Value $jsonText
            Write-Log "Updated settings.json with required values while preserving existing settings"
        } catch {
            Write-Log "Error processing settings.json: $($_.Exception.Message)" "ERROR"
            Write-Log "Creating new settings.json with default values"
            
            $defaultJson = @"
{
  "env": {
    "ANTHROPIC_BASE_URL": "https://llmgateway.itg.ti.com",
    "ANTHROPIC_MODEL": "claude-sonnet-4-5",
    "ANTHROPIC_SMALL_FAST_MODEL": = "claude-3-5-haiku",
    "CLAUDE_CODE_API_KEY_HELPER_TTL_MS": "3300000",
    "DISABLE_AUTOUPDATER": "true",
    "DISABLE_INSTALLATION_CHECKS": "true",
    "CLAUDE_CODE_DISABLE_EXPERIMENTAL_BETAS": "1",
    "ANTHROPIC_CUSTOM_HEADERS": "x-litellm-team-id: DAP_SG_CLAUDE_CODE"
  },
  "autoUpdatesChannel": "stable",
  "retryFailedApiCalls": true,
  "experimentalFeatures": {
    "extendedChatHistory": true
  }
}
"@
            Set-Content -Path $settingsPath -Value $defaultJson
        }
    } else {
        Write-Log "Creating new settings.json at $settingsPath"
        
        $defaultJson = @"
{
  "env": {
    "ANTHROPIC_BASE_URL": "https://llmgateway.itg.ti.com",
    "ANTHROPIC_MODEL": "claude-sonnet-4-5",
    "ANTHROPIC_SMALL_FAST_MODEL": "claude-3-5-haiku",
    "CLAUDE_CODE_API_KEY_HELPER_TTL_MS": "3300000",
    "DISABLE_AUTOUPDATER": "true",
    "DISABLE_INSTALLATION_CHECKS": "true",
    "CLAUDE_CODE_DISABLE_EXPERIMENTAL_BETAS": "1",
    "ANTHROPIC_CUSTOM_HEADERS": "x-litellm-team-id: DAP_SG_CLAUDE_CODE"
  },
  "autoUpdatesChannel": "stable",
  "retryFailedApiCalls": true,
  "experimentalFeatures": {
    "extendedChatHistory": true
  }
}
"@
        Set-Content -Path $settingsPath -Value $defaultJson
    }
        
    # Ensure PowerShell execution policy allows script execution
    Write-Log "Setting PowerShell execution policy to allow script execution"
    Set-ExecutionPolicy -ExecutionPolicy RemoteSigned -Scope CurrentUser -Force
    
    Write-Log "Setup completed successfully"
    
    Write-Host "`nClaude Code has been successfully installed and configured!" -ForegroundColor Green
    Write-Host "Log file is available at: $logFile" -ForegroundColor Cyan
} catch {
    $errorMessage = $_.Exception.Message
    Write-Log "Error during setup: $errorMessage" "ERROR"
    Write-Host "`nSetup failed: $errorMessage" -ForegroundColor Red
    Write-Host "Check log file for details: $logFile" -ForegroundColor Yellow
    exit 1
}