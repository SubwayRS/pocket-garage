param(
    [Parameter(Mandatory = $true)]
    [string]$Version,

    [Parameter(Mandatory = $true)]
    [string]$Notes,

    [switch]$LocalRelease,
    [switch]$NoPush
)

$ErrorActionPreference = 'Stop'
$cleanVer = $Version.Trim().TrimStart('v', 'V')
$tag = "v$cleanVer"
$repoRoot = Split-Path -Parent $PSScriptRoot
Set-Location $repoRoot

if ($LocalRelease -and -not $NoPush) {
    throw "Use -LocalRelease -NoPush, then upload the APK to a GitHub draft before pushing the tag."
}
if ($cleanVer -notmatch '^\d+\.\d+(\.\d+)?$') { throw "Invalid version" }
if (git tag --list $tag) { throw "Tag already exists: $tag" }

# 1. Warn if working tree has unexpected edits
$dirty = git status --porcelain
if ($dirty) {
    Write-Warning "Working tree has uncommitted changes:"
    $dirty | ForEach-Object { Write-Host "  $_" }
}

# 2. Bump versionCode / versionName in app/build.gradle
$gradlePath = Join-Path $repoRoot 'app\build.gradle'
$gradleText = [System.IO.File]::ReadAllText($gradlePath, [System.Text.Encoding]::UTF8)
if ($gradleText -notmatch 'versionCode\s+(\d+)') {
    throw "Could not find versionCode in app/build.gradle"
}
$oldCode = [int]$Matches[1]
$newCode = $oldCode + 1

$gradleText = $gradleText -replace 'versionCode\s+\d+', "versionCode $newCode"
$gradleText = $gradleText -replace "versionName\s+'[^']+'", "versionName '$cleanVer'"
[System.IO.File]::WriteAllText($gradlePath, $gradleText, (New-Object System.Text.UTF8Encoding($false)))
Write-Host "Updated app/build.gradle -> versionCode=$newCode, versionName='$cleanVer'"

# 3. Update update.json (UTF-8 without BOM)
$updateObj = [ordered]@{
    versionCode = $newCode
    versionName = $cleanVer
    changelog   = $Notes.Trim()
    apkUrl      = "https://gitee.com/subwayrs/pocket-garage/releases/download/$tag/PocketGarage-$tag.apk"
    releaseUrl  = "https://gitee.com/subwayrs/pocket-garage/releases/tag/$tag"
}
if ($LocalRelease) {
    & gradle :app:assembleRelease --console=plain
    if ($LASTEXITCODE -ne 0) { throw "Release build failed." }
    $apk = "PocketGarage-$tag.apk"
    Copy-Item -LiteralPath 'app/build/outputs/apk/release/app-release.apk' -Destination $apk
    $updateObj['apkSha256'] = (Get-FileHash -LiteralPath $apk -Algorithm SHA256).Hash.ToLowerInvariant()
}
$updateJson = $updateObj | ConvertTo-Json -Depth 4
$updatePath = Join-Path $repoRoot 'update.json'
[System.IO.File]::WriteAllText($updatePath, ($updateJson + "`n"), (New-Object System.Text.UTF8Encoding($false)))
Write-Host "Updated update.json -> $tag"

# 4. Commit and create annotated tag
git add app/build.gradle update.json
git commit -m "release: $tag"
if ($LASTEXITCODE -ne 0) { throw "Commit failed." }
git tag -a $tag -m "Pocket Garage $tag"
if ($LASTEXITCODE -ne 0) { throw "Tag creation failed." }
Write-Host "Created commit and tag $tag"

# 5. Push to GitHub (triggers GitHub Actions build + GitHub Release + Gitee sync)
if (-not $NoPush) {
    $env:GIT_TERMINAL_PROMPT = '0'
    git push --atomic origin main "refs/tags/$tag"
    if ($LASTEXITCODE -ne 0) { throw "Push failed." }
    Write-Host "Pushed main and $tag to GitHub. Actions will build & mirror to Gitee automatically."
} else {
    Write-Host "Skipped push (-NoPush specified)."
}
