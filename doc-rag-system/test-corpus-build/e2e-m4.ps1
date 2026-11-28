# M4 end-to-end test (ASCII-only; Chinese data loaded from UTF-8 data files)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http
$base = 'http://localhost:8080'
$dir  = 'C:\Users\Administrator\Desktop\doc-rag-system-workspace\doc-rag-system\test-corpus-build'
$results = New-Object System.Collections.ArrayList
$fail = 0

function Step([string]$name, [bool]$ok, [string]$detail, $payload) {
    $script:fail += $(if ($ok) { 0 } else { 1 })
    $obj = [ordered]@{ step = $name; pass = $ok; detail = $detail; data = $payload }
    [void]$script:results.Add($obj)
    Write-Output ("[{0}] {1} - {2}" -f ($(if ($ok) {'PASS'} else {'FAIL'})), $name, $detail)
}

function Api($sess, [string]$method, [string]$uri, [string]$body) {
    try {
        if ($body) {
            $r = Invoke-WebRequest -Uri $uri -Method $method -WebSession $sess -UseBasicParsing `
                 -ContentType 'application/json; charset=utf-8' -Body $body -TimeoutSec 120
        } else {
            $r = Invoke-WebRequest -Uri $uri -Method $method -WebSession $sess -UseBasicParsing -TimeoutSec 120
        }
        $txt = (New-Object System.IO.StreamReader($r.RawContentStream, [System.Text.Encoding]::UTF8)).ReadToEnd()
        return ,($txt | ConvertFrom-Json)
    } catch {
        $resp = $_.Exception.Response
        if ($resp) {
            $txt = (New-Object System.IO.StreamReader($resp.GetResponseStream(), [System.Text.Encoding]::UTF8)).ReadToEnd()
            return ,($txt | ConvertFrom-Json)
        }
        throw
    }
}

function Upload($sess, [string]$path, [string]$title) {
    $handler = New-Object System.Net.Http.HttpClientHandler
    $handler.CookieContainer = $sess.Cookies
    $client = New-Object System.Net.Http.HttpClient($handler)
    $client.Timeout = [TimeSpan]::FromSeconds(60)
    try {
        $content = New-Object System.Net.Http.MultipartFormDataContent
        $bytes = [System.IO.File]::ReadAllBytes($path)
        $fc = New-Object System.Net.Http.ByteArrayContent(,$bytes)
        $fc.Headers.ContentType = [System.Net.Http.Headers.MediaTypeHeaderValue]::Parse('application/octet-stream')
        $content.Add($fc, 'file', [System.IO.Path]::GetFileName($path))
        $content.Add((New-Object System.Net.Http.StringContent($title, [System.Text.Encoding]::UTF8)), 'title')
        $resp = $client.PostAsync("$script:base/api/documents", $content).GetAwaiter().GetResult()
        $rb = $resp.Content.ReadAsByteArrayAsync().GetAwaiter().GetResult()
        return ,([System.Text.Encoding]::UTF8.GetString($rb) | ConvertFrom-Json)
    } finally { $client.Dispose() }
}

# ---------- Phase 1: teacher uploads + submits ----------
$teacher = $null
Invoke-WebRequest -Uri "$base/api/auth/login" -Method Post -UseBasicParsing -SessionVariable sess `
    -ContentType 'application/json; charset=utf-8' -Body '{"username":"teacher1","password":"123456"}' | Out-Null
$teacher = $sess

$titles = @{}
Get-ChildItem "$dir\uploads-done" -ErrorAction SilentlyContinue | Out-Null
foreach ($line in [System.IO.File]::ReadAllLines("$dir\titles.txt", [System.Text.Encoding]::UTF8)) {
    $p = $line.Split('|'); $titles[$p[0]] = $p[1]
}

$ids = @{}
foreach ($f in @('stack.md','graph.md','sort.docx','search.pptx')) {
    $up = Upload $teacher "$dir\$f" $titles[$f]
    $ok = ($up.code -eq 'OK')
    Step "upload $f" $ok ("code=" + $up.code) $up.data
    if ($ok) {
        $ids[$f] = $up.data.id
        $st = Api $teacher Post "$base/api/documents/$($up.data.id)/submit" '{}'
        Step "submit $f (id=$($up.data.id))" ($st.code -eq 'OK') ("code=" + $st.code) $null
    }
}
# draft: upload only (stays draft, must NOT be recalled)
$up = Upload $teacher "$dir\draft.md" $titles['draft.md']
Step 'upload draft.md (no submit)' ($up.code -eq 'OK') ("code=" + $up.code) $up.data

# ---------- Phase 2: admin approves, wait for published ----------
Invoke-WebRequest -Uri "$base/api/auth/login" -Method Post -UseBasicParsing -SessionVariable sess2 `
    -ContentType 'application/json; charset=utf-8' -Body '{"username":"admin1","password":"123456"}' | Out-Null
$admin = $sess2

foreach ($f in $ids.Keys) {
    $rv = Api $admin Post "$base/api/reviews/$($ids[$f])" '{"approve":true}'
    Step "approve $f (id=$($ids[$f]))" ($rv.code -eq 'OK') ("code=" + $rv.code) $null
}

$published = $false
$deadline = (Get-Date).AddSeconds(120)
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 3
    $list = Api $admin Get "$base/api/documents/all" $null
    $mine = @($list.data | Where-Object { $_.status -eq 'published' -and $_.title -in @($titles.Values) })
    $failed = @($list.data | Where-Object { $_.status -eq 'parse_failed' })
    if ($mine.Count -ge 4) { $published = $true; break }
    if ($failed.Count -gt 0) {
        Step 'wait published' $false ('parse_failed detected: ' + ($failed | ForEach-Object { $_.title + ':' + $_.failReason }) -join '; ') $null
        $published = $false; break
    }
}
Step 'async parse -> published (4 docs)' $published ("published count check") $null

# ---------- Phase 3: student asks ----------
Invoke-WebRequest -Uri "$base/api/auth/login" -Method Post -UseBasicParsing -SessionVariable sess3 `
    -ContentType 'application/json; charset=utf-8' -Body '{"username":"student1","password":"123456"}' | Out-Null
$student = $sess3

$questions = [System.IO.File]::ReadAllLines("$dir\questions.txt", [System.Text.Encoding]::UTF8) | Where-Object { $_.Trim() }
$expect = @('normal','normal','normal','normal','no_evidence','no_evidence')
$askOutputs = @()
$idx = 0
foreach ($q in $questions) {
    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    $a = Api $student Post "$base/api/qa/ask" ('{"question":"' + ($q -replace '"','\"') + '"}')
    $sw.Stop()
    $exp = $expect[$idx]
    $ok = ($a.code -eq 'OK' -and $a.data.answerType -eq $exp -and $a.data.recordSaved -eq $true)
    if ($exp -eq 'normal' -and $ok) { $ok = (@($a.data.sources).Count -gt 0) }
    $out = [ordered]@{
        question = $q; expected = $exp; answerType = $a.data.answerType
        elapsedMs = $sw.ElapsedMilliseconds; recordId = $a.data.recordId
        sources = @($a.data.sources | ForEach-Object { [ordered]@{ docTitle = $_.docTitle; location = $_.location; seq = $_.seq } })
        answerPreview = $(if ($a.data.answer) { $a.data.answer.Substring(0, [Math]::Min(120, $a.data.answer.Length)) } else { $a.data.message })
    }
    $askOutputs += $out
    Step ("ask Q$($idx+1) [$exp]") $ok ("type=$($a.data.answerType) ms=$($sw.ElapsedMilliseconds) srcs=$(@($a.data.sources).Count)") $out
    $idx++
}

# ---------- Phase 4: offline -> not recalled -> republish ----------
$sortId = $ids['sort.docx']
$off = Api $admin Post "$base/api/documents/$sortId/offline" '{}'
Step 'offline sort.docx' ($off.code -eq 'OK') ("code=" + $off.code) $null
$a2 = Api $student Post "$base/api/qa/ask" ('{"question":"' + ($questions[1] -replace '"','\"') + '"}')
$ok2 = ($a2.data.answerType -ne 'normal' -or (@($a2.data.sources | Where-Object { $_.docTitle -eq $titles['sort.docx'] }).Count -eq 0))
Step 'BR-doc-01: offline doc not recalled' $ok2 ("type=$($a2.data.answerType)") $null

$rp = Api $admin Post "$base/api/documents/$sortId/republish" '{}'
Step 'republish sort.docx' ($rp.code -eq 'OK') ("code=" + $rp.code) $null
$repub = $false
$deadline = (Get-Date).AddSeconds(90)
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 3
    $list = Api $admin Get "$base/api/documents/all" $null
    if (@($list.data | Where-Object { $_.id -eq $sortId -and $_.status -eq 'published' }).Count -eq 1) { $repub = $true; break }
}
Step 'republish -> published again' $repub '' $null
if ($repub) {
    $a3 = Api $student Post "$base/api/qa/ask" ('{"question":"' + ($questions[1] -replace '"','\"') + '"}')
    Step 'republished doc recalled again' ($a3.data.answerType -eq 'normal') ("type=$($a3.data.answerType)") $null
}

# ---------- summary ----------
$results | ConvertTo-Json -Depth 6 | Out-File "$dir\results\e2e-result.json" -Encoding utf8
Write-Output ("SUMMARY: " + $(if ($fail -eq 0) { 'ALL PASS' } else { "$fail FAILED" }))
