# Import the Android source trees into ALVIS without replacing the ALVIS web UI.
$ErrorActionPreference = "Stop"

$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$temp = Join-Path ([System.IO.Path]::GetTempPath()) ("alvis-import-" + [guid]::NewGuid().ToString("N"))
$alvis = Join-Path $temp "alvis"
$coucou = Join-Path $temp "coucou"

New-Item -ItemType Directory -Force -Path $temp | Out-Null
try {
    git clone --depth 1 --filter=blob:none --sparse https://github.com/kinjal-devs/mika.git $alvis
    if ($LASTEXITCODE -ne 0) { throw "Could not clone ALVIS." }
    git -C $alvis sparse-checkout set app core gradle
    if ($LASTEXITCODE -ne 0) { throw "Could not prepare ALVIS source checkout." }

    git clone --depth 1 --filter=blob:none --sparse https://github.com/Louis-CFM/coucou.git $coucou
    if ($LASTEXITCODE -ne 0) { throw "Could not clone Coucou." }
    git -C $coucou sparse-checkout set android
    if ($LASTEXITCODE -ne 0) { throw "Could not prepare Coucou Android source checkout." }

    foreach ($path in @("app", "core", "gradle")) {
        $destination = Join-Path $root $path
        if (Test-Path $destination) {
            throw "Destination '$path' already exists. Stop rather than overwrite existing ALVIS files."
        }
        Copy-Item -Recurse -Force (Join-Path $alvis $path) $destination
    }

    foreach ($file in @("settings.gradle.kts", "build.gradle.kts", "gradle.properties", "gradlew", "gradlew.bat", "LICENSE", "NOTICE", ".gitattributes")) {
        $source = Join-Path $alvis $file
        if (Test-Path $source) {
            $destination = Join-Path $root $file
            if (Test-Path $destination) {
                if ($file -in @("LICENSE", "NOTICE", ".gitattributes")) {
                    Copy-Item -Force $source (Join-Path $root ("ALVIS-" + $file.TrimStart('.')))
                } else {
                    throw "Root file '$file' already exists. Review it manually before replacing."
                }
            } else {
                Copy-Item -Force $source $destination
            }
        }
    }

    $coucouDestination = Join-Path $root "references/coucou-android"
    if (Test-Path $coucouDestination) {
        throw "Destination 'references/coucou-android' already exists. Stop rather than overwrite."
    }
    New-Item -ItemType Directory -Force -Path (Split-Path $coucouDestination) | Out-Null
    Copy-Item -Recurse -Force (Join-Path $coucou "android") $coucouDestination

    Write-Host "Source import completed. ALVIS web files and .github workflows were left untouched."
    Write-Host "Next: reconcile Gradle, AndroidManifest.xml, application ID, and Coucou island components before building."
}
finally {
    if (Test-Path $temp) { Remove-Item -Recurse -Force $temp }
}
