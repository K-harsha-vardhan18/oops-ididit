# Builds the submission ZIP from the last commit, into submission\.
#   powershell -ExecutionPolicy Bypass -File scripts\make-zip.ps1
#   Add -IgnoreUncommitted to leave out changes that are not committed.
param([switch]$IgnoreUncommitted)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot

if (-not (Test-Path (Join-Path $root '.git')) -or -not (Get-Command git -ErrorAction SilentlyContinue)) {
    Write-Host 'This is not a git copy of the project, or git is not installed. The ZIP is made from the last commit.'
    exit 1
}

$changes = git -C $root status --porcelain
if ($changes) {
    Write-Host 'These changes are not committed, so they would be missing from the ZIP:'
    $changes | ForEach-Object { Write-Host $_ }
    if (-not $IgnoreUncommitted) {
        Write-Host 'No ZIP was made. Commit them first, or add -IgnoreUncommitted to leave them out.'
        exit 1
    }
    Write-Host 'Going on without them.'
}

$commit = git -C $root rev-parse --short=8 HEAD
$folder = Join-Path $root 'submission'
$zip = Join-Path $folder "meet-the-ambulance-$commit.zip"
New-Item -ItemType Directory -Force $folder | Out-Null
# The two settings give the same line ends on every computer.
git -C $root -c core.autocrlf=false -c core.eol=lf archive --format=zip --prefix=meet-the-ambulance/ -o $zip HEAD
if ($LASTEXITCODE -ne 0) { exit 1 }

Add-Type -AssemblyName System.IO.Compression.FileSystem
$archive = [System.IO.Compression.ZipFile]::OpenRead($zip)
$files = @($archive.Entries | ForEach-Object { $_.FullName -replace '^meet-the-ambulance/', '' } |
        Where-Object { $_ -and -not $_.EndsWith('/') })
$archive.Dispose()

$unwanted = @($files -match '(^|/)(\.git|node_modules|target|dist|superset|submission)/|(^|/)\.env$|\.local$|\.(log|db)$')
if ($unwanted) {
    Remove-Item $zip
    Write-Host 'No ZIP was made. These files must not be in it:'
    $unwanted | ForEach-Object { Write-Host $_ }
    exit 1
}

Write-Host "Made $zip from commit $commit on branch $(git -C $root branch --show-current)"
Write-Host "Size: $([math]::Floor((Get-Item $zip).Length / 1KB)) KB, $($files.Count) files"
Write-Host ''
Write-Host 'Files by folder:'
$files | Group-Object { if ($_.Contains('/')) { $_.Split('/')[0] + '/' } else { '(top folder)' } } |
    Sort-Object Name | ForEach-Object { Write-Host ('{0,6}  {1}' -f $_.Count, $_.Name) }
