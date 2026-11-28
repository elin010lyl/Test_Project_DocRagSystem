# M5 core-loop demo + performance initial test (ASCII-only; Chinese data from UTF-8 files)
# Flow: teacher upload+submit -> admin approve -> async parse publish -> student ask with sources
#       -> student feedback -> admin review (+ permission boundaries, record filters, perf timing)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http
$base = 'http://localhost:8080'
$dir  = 'C:\Users\Administrator\Desktop\doc-rag-system-workspace\doc-rag-system\test-corpus-build'
$results = New-Object System.Collections.ArrayList
$perf    = New-Object System.Collections.ArrayList
$fail = 0

function Step([string]$name, [bool]$ok, [string]$detail, $payload) {
    $script:fail += $(if ($ok) { 0 } else { 1 })
    $obj = [ordered]@{ step = $name; pass = $ok; detail = $detail; data = $payload }
    [void]$script:results.Add($obj)
    Write-Output ("[{0}] {1} - {2}" -f ($(if ($ok) {'PASS'} else {'FAIL'})), $name, $detail)
}

function Perf([string]$op, [long]$ms, [int]$limitMs) {
    $ok = $ms -lt $limitMs
    $script:fail += $(if ($ok) { 0 } else { 1 })
    [void]$script:perf.Add([ordered]@{ op = $op; elapsedMs = $ms; limitMs = $limitMs; pass = $ok })
    Write-Host ("[PERF] {0}: {1} ms (limit {2}) - {3}" -f $op, $ms, $limitMs, $(if ($ok) {'PASS'} else {'FAIL'}))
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
            # PS 5.1 pre-reads error response bodies into ErrorDetails; stream itself may be consumed
            $txt = $_.ErrorDetails.Message
            if (-not $txt) {
                $txt = (New-Object System.IO.StreamReader($resp.GetResponseStream(), [System.Text.Encoding]::UTF8)).ReadToEnd()
            }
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

function Login([string]$user) {
    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    Invoke-WebRequest -Uri "$script:base/api/auth/login" -Method Post -UseBasicParsing -SessionVariable s `
        -ContentType 'application/json; charset=utf-8' -Body ('{"username":"' + $user + '","password":"123456"}') | Out-Null
    $sw.Stop()
    Perf ("login " + $user) $sw.ElapsedMilliseconds 3000
    return $s
}

# ---------- load UTF-8 data ----------
$titles = @{}
foreach ($line in [System.IO.File]::ReadAllLines("$dir\titles.txt", [System.Text.Encoding]::UTF8)) {
    $p = $line.Split('|'); $titles[$p[0]] = $p[1]
}
$fbComment = ([System.IO.File]::ReadAllLines("$dir\fb-comment.txt", [System.Text.Encoding]::UTF8) | Where-Object { $_.Trim() })[0]
$questions = [System.IO.File]::ReadAllLines("$dir\questions.txt", [System.Text.Encoding]::UTF8) | Where-Object { $_.Trim() }

# ---------- Phase A: logins (perf < 3s each) ----------
$teacher = Login 'teacher1'
$admin   = Login 'admin1'
$student = Login 'student1'

# ---------- Phase B: teacher uploads + submits ----------
$title = $titles['stack.md']
$sw = [System.Diagnostics.Stopwatch]::StartNew()
$up = Upload $teacher "$dir\stack.md" $title
$sw.Stop()
Perf 'teacher upload doc' $sw.ElapsedMilliseconds 3000
Step 'upload stack.md' ($up.code -eq 'OK') ("code=" + $up.code) $null
$docId = $up.data.id

$sw = [System.Diagnostics.Stopwatch]::StartNew()
$st = Api $teacher Post "$base/api/documents/$docId/submit" '{}'
$sw.Stop()
Perf 'teacher submit for review' $sw.ElapsedMilliseconds 3000
Step 'submit -> pending (AC-doc-01)' ($st.code -eq 'OK') ("code=" + $st.code) $null

# teacher cannot review others' doc (AC-doc-07 / BR-doc-03)
$tr = Api $teacher Post "$base/api/reviews/$docId" '{"approve":true}'
Step 'teacher cannot review doc (AC-doc-07)' ($tr.code -eq 'A0002') ("code=" + $tr.code) $null

# ---------- Phase C: admin approves -> async parse -> published ----------
$sw = [System.Diagnostics.Stopwatch]::StartNew()
$rv = Api $admin Post "$base/api/reviews/$docId" '{"approve":true}'
$sw.Stop()
Perf 'admin approve doc' $sw.ElapsedMilliseconds 3000
Step 'admin approve' ($rv.code -eq 'OK') ("code=" + $rv.code) $null

$published = $false
$deadline = (Get-Date).AddSeconds(90)
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 3
    $list = Api $admin Get "$base/api/documents/all" $null
    if (@($list.data | Where-Object { $_.id -eq $docId -and $_.status -eq 'published' }).Count -eq 1) { $published = $true; break }
}
Step 'async parse -> published (AC-doc-04)' $published '' $null

# ---------- Phase D: student asks (perf < 15s, normal + source) ----------
$sw = [System.Diagnostics.Stopwatch]::StartNew()
$a = Api $student Post "$base/api/qa/ask" ('{"question":"' + ($questions[0] -replace '"','\"') + '"}')
$sw.Stop()
Perf 'qa ask (RAG full chain)' $sw.ElapsedMilliseconds 15000
$recId = $a.data.recordId
$askOut = [ordered]@{
    answerType = $a.data.answerType; recordId = $recId
    sources = @($a.data.sources | ForEach-Object { [ordered]@{ docTitle = $_.docTitle; location = $_.location } })
    answerPreview = $(if ($a.data.answer) { $a.data.answer.Substring(0, [Math]::Min(100, $a.data.answer.Length)) } else { $a.data.message })
}
Step 'ask Q1 normal with sources (AC-qa-01)' ($a.code -eq 'OK' -and $a.data.answerType -eq 'normal' -and @($a.data.sources).Count -gt 0 -and $recId) ("type=$($a.data.answerType) srcs=$(@($a.data.sources).Count) recordId=$recId") $askOut

# ---------- Phase E: student feedback (AC-fb-01) ----------
$body = ('{"qaRecordId":' + $recId + ',"type":"useless","comment":"' + ($fbComment -replace '"','\"') + '"}')
$sw = [System.Diagnostics.Stopwatch]::StartNew()
$fb = Api $student Post "$base/api/feedbacks" $body
$sw.Stop()
Perf 'student submit feedback' $sw.ElapsedMilliseconds 3000
Step 'feedback saved (AC-fb-01)' ($fb.code -eq 'OK') ("code=" + $fb.code) $null
$fbId = $fb.data.id

$fb2 = Api $student Post "$base/api/feedbacks" $body
Step 'duplicate feedback rejected (B0302)' ($fb2.code -eq 'B0302') ("code=" + $fb2.code) $null

# ---------- Phase F: teacher cannot review feedback (AC-fb-02) ----------
$tr2 = Api $teacher Post "$base/api/feedbacks/$fbId/review" '{"result":"confirmed"}'
Step 'teacher cannot review feedback (AC-fb-02)' ($tr2.code -eq 'A0002') ("code=" + $tr2.code) $null

# ---------- Phase G: admin reviews feedback ----------
$sw = [System.Diagnostics.Stopwatch]::StartNew()
$rv2 = Api $admin Post "$base/api/feedbacks/$fbId/review" '{"result":"confirmed"}'
$sw.Stop()
Perf 'admin review feedback' $sw.ElapsedMilliseconds 3000
Step 'admin review -> confirmed' ($rv2.code -eq 'OK' -and $rv2.data.reviewStatus -eq 'confirmed') ("code=" + $rv2.code) $null

$rv3 = Api $admin Post "$base/api/feedbacks/$fbId/review" '{"result":"confirmed"}'
Step 're-review rejected (B0303)' ($rv3.code -eq 'B0303') ("code=" + $rv3.code) $null

# ---------- Phase H: teacher/admin see feedback via records + feedback list ----------
$all = Api $teacher Get "$base/api/records/all" $null
$mine = @($all.data | Where-Object { $_.id -eq $recId })
Step 'teacher sees feedback on record (AC-fb-01)' ($mine.Count -eq 1 -and $mine[0].feedback -and $mine[0].feedback.type -eq 'useless' -and $mine[0].feedback.comment -eq $fbComment) '' $null

$fbAll = Api $teacher Get "$base/api/feedbacks/all" $null
$fmine = @($fbAll.data | Where-Object { $_.id -eq $fbId })
Step 'teacher sees review status in feedback list (AC-fb-01)' ($fmine.Count -eq 1 -and $fmine[0].reviewStatus -eq 'confirmed') '' $null

# ---------- Phase I: record filters (FR-rec-02 / AC-rec-01 / AC-rec-02) ----------
$today = (Get-Date).ToString('yyyy-MM-dd')
$yest  = (Get-Date).AddDays(-1).ToString('yyyy-MM-dd')
$ekw = [System.Uri]::EscapeDataString($questions[0])

$r1 = Api $student Get "$base/api/records/my?keyword=$ekw" $null
Step 'student filter keyword hits (AC-rec-01)' (@($r1.data | Where-Object { $_.id -eq $recId }).Count -eq 1) ("rows=$(@($r1.data).Count)") $null

$r2 = Api $student Get "$base/api/records/my?from=$today&to=$today" $null
Step 'student filter date=today hits' (@($r2.data | Where-Object { $_.id -eq $recId }).Count -eq 1) ("rows=$(@($r2.data).Count)") $null

$r3 = Api $student Get "$base/api/records/my?to=$yest" $null
Step 'student filter date<=yesterday excludes new record' (@($r3.data | Where-Object { $_.id -eq $recId }).Count -eq 0) ("rows=$(@($r3.data).Count)") $null

$r4 = Api $student Get "$base/api/records/all" $null
Step 'student cannot access /records/all (AC-rec-02)' ($r4.code -eq 'A0002') ("code=" + $r4.code) $null

$r5 = Api $admin Get "$base/api/records/all?keyword=$ekw" $null
Step 'admin filter keyword hits' (@($r5.data | Where-Object { $_.id -eq $recId }).Count -eq 1) ("rows=$(@($r5.data).Count)") $null

# ---------- summary ----------
$results | ConvertTo-Json -Depth 6 | Out-File "$dir\results\e2e-m5-result.json" -Encoding utf8
$perf    | ConvertTo-Json -Depth 4 | Out-File "$dir\results\perf-m5.json" -Encoding utf8
Write-Output ("SUMMARY: " + $(if ($fail -eq 0) { 'ALL PASS' } else { "$fail FAILED" }))
