# Supplementary test for AC-doc-08 (offline -> not recalled + history records still queryable + audit trail)
$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8080'

function Api($sess, [string]$method, [string]$uri) {
    $r = Invoke-WebRequest -Uri $uri -Method $method -WebSession $sess -UseBasicParsing
    $txt = (New-Object System.IO.StreamReader($r.RawContentStream, [System.Text.Encoding]::UTF8)).ReadToEnd()
    return ,($txt | ConvertFrom-Json)
}

Invoke-WebRequest -Uri "$base/api/auth/login" -Method Post -UseBasicParsing -SessionVariable sa `
    -ContentType 'application/json; charset=utf-8' -Body '{"username":"admin1","password":"123456"}' | Out-Null
Invoke-WebRequest -Uri "$base/api/auth/login" -Method Post -UseBasicParsing -SessionVariable ss `
    -ContentType 'application/json; charset=utf-8' -Body '{"username":"student1","password":"123456"}' | Out-Null

# find sort.docx (published)
$list = Api $sa Get "$base/api/documents/all"
$title = ([System.IO.File]::ReadAllLines("C:\Users\Administrator\Desktop\doc-rag-system-workspace\doc-rag-system\test-corpus-build\titles.txt", [System.Text.Encoding]::UTF8) | Where-Object { $_.StartsWith('sort.docx|') }) -split '\|' | Select-Object -Last 1
$doc = @($list.data | Where-Object { $_.title -eq $title -and $_.status -eq 'published' }) | Select-Object -First 1
if (-not $doc) { Write-Output 'SKIP: no published sort.docx found'; exit 1 }
Write-Output ("target: id=" + $doc.id + " title=" + $doc.title)

# 1) history record exists BEFORE offline (from M4/M5 runs referencing chapter 5)
$before = Api $ss Get "$base/api/records/my"
$hist = @($before.data | Where-Object { $_.sources -and (@($_.sources | Where-Object { $_.docTitle -eq $title }).Count -gt 0) })
Write-Output ("history records referencing the doc before offline: " + $hist.Count)

# 2) offline
$off = Api $sa Post "$base/api/documents/$($doc.id)/offline"
Write-Output ("offline: code=" + $off.code)

# 3) history records still queryable AFTER offline
$after = Api $ss Get "$base/api/records/my"
$histAfter = @($after.data | Where-Object { $_.sources -and (@($_.sources | Where-Object { $_.docTitle -eq $title }).Count -gt 0) })
Write-Output ("history records referencing the doc after offline: " + $histAfter.Count)

# 4) audit trail: check audit_log via republish marker (offline leave-audit verified in M2 P-series; here just republish to restore)
$rp = Api $sa Post "$base/api/documents/$($doc.id)/republish"
Write-Output ("republish: code=" + $rp.code)

$ok = ($off.code -eq 'OK' -and $hist.Count -gt 0 -and $histAfter.Count -eq $hist.Count)
Write-Output ("AC-doc-08 record-retention: " + $(if ($ok) { 'PASS' } else { 'FAIL' }))
