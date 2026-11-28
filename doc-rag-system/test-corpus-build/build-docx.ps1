# ASCII-only script: build minimal .docx (OOXML zip) for POI parse testing.
# Chinese filenames are handled outside this script to avoid PS 5.1 encoding issues.
Add-Type -AssemblyName System.IO.Compression

$build = "C:\Users\Administrator\Desktop\doc-rag-system-workspace\doc-rag-system\test-corpus-build"

$ct   = [System.IO.File]::ReadAllBytes("$build\ct.xml")
$rels = [System.IO.File]::ReadAllBytes("$build\rels.xml")
$doc  = [System.IO.File]::ReadAllBytes("$build\document.xml")

$zipPath = Join-Path $build "sort.docx"
if (Test-Path $zipPath) { Remove-Item $zipPath -Force }

$fs = [System.IO.File]::Open($zipPath, [System.IO.FileMode]::Create)
$archive = New-Object System.IO.Compression.ZipArchive($fs, [System.IO.Compression.ZipArchiveMode]::Create)

foreach ($pair in @(@("[Content_Types].xml", $ct), @("_rels/.rels", $rels), @("word/document.xml", $doc))) {
    $entry = $archive.CreateEntry($pair[0])
    $stream = $entry.Open()
    $stream.Write($pair[1], 0, $pair[1].Length)
    $stream.Dispose()
}
$archive.Dispose()
$fs.Dispose()
Write-Output ("OK " + (Get-Item $zipPath).Length + " bytes")
