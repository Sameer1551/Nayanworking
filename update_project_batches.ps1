# =========================================================
# ADVANCED GITHUB CONTRIBUTION GENERATOR (SAFE VERSION)
# =========================================================

$remoteUrl = "https://github.com/Sameer1551/Nayanworking.git"

$sourceDir = Join-Path $PSScriptRoot ".update_source"
$memoryFile = Join-Path $PSScriptRoot ".upload_memory.json"

# =========================================================
# SETTINGS
# =========================================================

$filesPerDay = 50
$chunksPerFile = 5

# Random delay between commits (seconds)
$minDelay = 20
$maxDelay = 90

# =========================================================
# RANDOM COMMIT MESSAGES
# =========================================================

$commitMessages = @(
    "Refactor module",
    "Improve structure",
    "Update logic",
    "Add functionality",
    "Fix issue",
    "Enhance component",
    "Cleanup code",
    "Optimize implementation",
    "Update feature",
    "Improve readability",
    "Minor improvements",
    "Code adjustments",
    "Refine implementation",
    "Progress update",
    "Feature enhancement"
)

# =========================================================
# CLONE OR UPDATE SOURCE REPOSITORY
# =========================================================

# Step 1: Ensure source directory exists
if (-not (Test-Path $sourceDir)) {
    New-Item -ItemType Directory -Path $sourceDir -Force | Out-Null
}

# Step 2: Check if source directory is empty
$sourceFilesCount = (Get-ChildItem -Path $sourceDir -Recurse -File).Count

if ($sourceFilesCount -eq 0) {
    Write-Host ""
    Write-Host "Source directory is empty. Bootstrapping from local files..." -ForegroundColor Cyan
    
    # Copy current project files to sourceDir (excluding .git, .update_source, and the script itself)
    $excludePatterns = @("\.git", "\.update_source", "\.upload_memory\.json", "update_project_batches\.ps1")
    
    Get-ChildItem -Path $PSScriptRoot -Recurse -File | ForEach-Object {
        $relativePath = $_.FullName.Substring($PSScriptRoot.Length + 1)
        
        $skip = $false
        foreach ($pattern in $excludePatterns) {
            if ($relativePath -match $pattern) {
                $skip = $true
                break
            }
        }
        
        if (-not $skip) {
            $targetPath = Join-Path $sourceDir $relativePath
            $targetFolder = Split-Path $targetPath
            
            if (-not (Test-Path $targetFolder)) {
                New-Item -Path $targetFolder -ItemType Directory -Force | Out-Null
            }
            
            Copy-Item $_.FullName $targetPath -Force
        }
    }
    
    Write-Host "Bootstrap complete. Found $((Get-ChildItem -Path $sourceDir -Recurse -File).Count) files." -ForegroundColor Green
} else {
    Write-Host ""
    Write-Host "Using existing files in source directory." -ForegroundColor Cyan
}

# =========================================================
# SAFETY CHECK
# =========================================================

if (-not (Test-Path (Join-Path $PSScriptRoot ".git"))) {

    Write-Host ""
    Write-Host "ERROR: Current folder is not a Git repository!" `
               -ForegroundColor Red

    Write-Host ""
    exit
}

# =========================================================
# ENSURE REMOTE EXISTS
# =========================================================

$remoteExists = git remote

if (-not $remoteExists) {

    Write-Host ""
    Write-Host "Adding remote origin..." -ForegroundColor Cyan
    Write-Host ""

    git remote add origin $remoteUrl
}

# =========================================================
# ENSURE UPSTREAM EXISTS
# =========================================================

$currentBranch = git branch --show-current

git rev-parse --abbrev-ref --symbolic-full-name "@{u}" 2>$null

if ($LASTEXITCODE -ne 0) {

    Write-Host ""
    Write-Host "Setting upstream branch..." -ForegroundColor Cyan
    Write-Host ""

    git push --set-upstream origin $currentBranch
}

# =========================================================
# CREATE MEMORY FILE IF NOT EXISTS
# =========================================================

if (-not (Test-Path $memoryFile)) {

    Write-Host ""
    Write-Host "Creating memory file..." -ForegroundColor Cyan
    Write-Host ""

    $initialMemory = @{
        nextFileIndex = 0
        completedFiles = @()
        lastRunDate = ""
        remoteUrl = $remoteUrl # Track which remote this memory belongs to
    }

    $initialMemory |
        ConvertTo-Json -Depth 10 |
        Set-Content $memoryFile
}

# =========================================================
# LOAD MEMORY & AUTO-RESET IF REMOTE CHANGED
# =========================================================

$memory = Get-Content $memoryFile -Raw | ConvertFrom-Json

# If remote URL doesn't match, or if it's a new repo, we might want to reset
if ($memory.remoteUrl -ne $remoteUrl) {
    Write-Host "Detected new/different remote URL. Resetting progress..." -ForegroundColor Yellow
    $memory.nextFileIndex = 0
    $memory.completedFiles = @()
    $memory.remoteUrl = $remoteUrl
}

# =========================================================
# LOAD MEMORY
# =========================================================

$memory = Get-Content $memoryFile -Raw | ConvertFrom-Json

# =========================================================
# GET SOURCE FILES
# =========================================================

$allFiles = Get-ChildItem `
    -Path $sourceDir `
    -Recurse `
    -File |
Where-Object {

    $_.FullName -notmatch "\\\.git\\"
}

# Stable ordering
$allFiles = $allFiles | Sort-Object FullName

# =========================================================
# DETERMINE TODAY'S FILES
# =========================================================

$startIndex = $memory.nextFileIndex

if ($startIndex -ge $allFiles.Count) {

    Write-Host ""
    Write-Host "===================================" `
               -ForegroundColor Green

    Write-Host "ALL FILES ALREADY UPLOADED" `
               -ForegroundColor Green

    Write-Host "===================================" `
               -ForegroundColor Green

    Write-Host ""

    exit
}

$endIndex = [Math]::Min(
    $startIndex + $filesPerDay - 1,
    $allFiles.Count - 1
)

$todayFiles = $allFiles[$startIndex..$endIndex]

# =========================================================
# SESSION INFO
# =========================================================

Write-Host ""
Write-Host "===================================" `
           -ForegroundColor Yellow

Write-Host "TODAY'S UPLOAD SESSION" `
           -ForegroundColor Yellow

Write-Host "===================================" `
           -ForegroundColor Yellow

Write-Host ""

Write-Host "Files Today : $($todayFiles.Count)"
Write-Host "Start Index : $startIndex"
Write-Host "End Index   : $endIndex"

Write-Host ""

# =========================================================
# PROCESS FILES
# =========================================================

foreach ($file in $todayFiles) {

    $relativePath = $file.FullName.Substring(
        $sourceDir.Length + 1
    )

    Write-Host ""
    Write-Host "Processing File: $relativePath" `
               -ForegroundColor Cyan

    # =====================================================
    # READ CONTENT
    # =====================================================

    $content = Get-Content $file.FullName

    if (-not $content -or $content.Count -eq 0) {

        Write-Host "Skipping Empty File" `
                   -ForegroundColor Yellow

        continue
    }

    # =====================================================
    # SPLIT INTO CHUNKS
    # =====================================================

    $totalLines = $content.Count

    $chunkSize = [Math]::Ceiling(
        $totalLines / $chunksPerFile
    )

    # =====================================================
    # PROCESS CHUNKS
    # =====================================================

    for ($chunk = 1; $chunk -le $chunksPerFile; $chunk++) {

        try {

            $endLine = [Math]::Min(
                $chunk * $chunkSize,
                $totalLines
            )

            if ($endLine -le 0) {
                continue
            }

            # =================================================
            # SAFE ARRAY HANDLING
            # =================================================

            if ($endLine -eq 1) {

                $partialContent = @($content[0])

            } else {

                $partialContent = $content[0..($endLine - 1)]
            }

            # =================================================
            # DESTINATION PATH
            # =================================================

            $destPath = Join-Path `
                $PSScriptRoot `
                $relativePath

            $destFolder = Split-Path $destPath

            # =================================================
            # CREATE FOLDER IF NEEDED
            # =================================================

            if (-not (Test-Path $destFolder)) {

                New-Item `
                    -Path $destFolder `
                    -ItemType Directory `
                    -Force | Out-Null
            }

            # =================================================
            # BACKUP EXISTING FILE
            # =================================================

            if (Test-Path $destPath) {

                Copy-Item `
                    $destPath `
                    "$destPath.backup" `
                    -Force
            }

            # =================================================
            # WRITE PARTIAL FILE
            # =================================================

            Set-Content `
                $destPath `
                $partialContent

            # =================================================
            # GIT ADD
            # =================================================

            git add "$relativePath"

            # =================================================
            # CHECK IF CHANGES EXIST
            # =================================================

            git diff --cached --quiet

            if ($LASTEXITCODE -ne 0) {

                $randomMessage = `
                    $commitMessages | Get-Random

                git commit `
                    -m "$randomMessage ($chunk/$chunksPerFile)" `
                    --quiet

                git push origin $currentBranch --quiet

                Write-Host `
                    "Commit $chunk/$chunksPerFile completed." `
                    -ForegroundColor Green

            } else {

                Write-Host `
                    "No changes detected. Skipping commit." `
                    -ForegroundColor Yellow
            }

            # =================================================
            # REMOVE BACKUP
            # =================================================

            if (Test-Path "$destPath.backup") {

                Remove-Item `
                    "$destPath.backup" `
                    -Force
            }

            # =================================================
            # RANDOM DELAY
            # =================================================

            if ($chunk -lt $chunksPerFile) {

                $delay = Get-Random `
                    -Minimum $minDelay `
                    -Maximum $maxDelay

                Write-Host `
                    "Waiting $delay seconds..." `
                    -ForegroundColor DarkYellow

                Start-Sleep -Seconds $delay
            }

        }
        catch {

            Write-Host ""
            Write-Host `
                "ERROR processing $relativePath" `
                -ForegroundColor Red

            Write-Host `
                $_.Exception.Message `
                -ForegroundColor Red

            # =============================================
            # RESTORE BACKUP IF EXISTS
            # =============================================

            if (Test-Path "$destPath.backup") {

                Copy-Item `
                    "$destPath.backup" `
                    $destPath `
                    -Force

                Remove-Item `
                    "$destPath.backup" `
                    -Force
            }

            continue
        }
    }

    # =====================================================
    # UPDATE MEMORY
    # =====================================================

    $memory.completedFiles += $relativePath

    $memory.completedFiles = `
        $memory.completedFiles |
        Select-Object -Unique
}

# =========================================================
# UPDATE NEXT FILE INDEX
# =========================================================

$memory.nextFileIndex = $endIndex + 1

$memory.lastRunDate = `
    (Get-Date).ToString("yyyy-MM-dd")

# =========================================================
# SAVE MEMORY
# =========================================================

$memory |
    ConvertTo-Json -Depth 10 |
    Set-Content $memoryFile

# =========================================================
# DONE
# =========================================================

Write-Host ""
Write-Host "===================================" `
           -ForegroundColor Green

Write-Host "UPLOAD SESSION COMPLETE" `
           -ForegroundColor Green

Write-Host "===================================" `
           -ForegroundColor Green

Write-Host ""

Write-Host `
    "Files Uploaded Today : $($todayFiles.Count)"

Write-Host `
    "Approx Contributions : $($todayFiles.Count * $chunksPerFile)"

Write-Host `
    "Next File Index      : $($memory.nextFileIndex)"

Write-Host ""

Write-Host `
    "Run script again tomorrow for next batch." `
    -ForegroundColor Yellow

Write-Host ""