# M6 Regression Test Suite
# Focus: document status transition matrix, permission boundaries, concurrent review
# ASCII-only script; Chinese data loaded from UTF-8 files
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

function Resubmit($sess, [long]$docId, [string]$path, [string]$title) {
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
        $resp = $client.PostAsync("$script:base/api/documents/$docId/resubmit", $content).GetAwaiter().GetResult()
        $rb = $resp.Content.ReadAsByteArrayAsync().GetAwaiter().GetResult()
        return ,([System.Text.Encoding]::UTF8.GetString($rb) | ConvertFrom-Json)
    } finally { $client.Dispose() }
}

function Login([string]$user) {
    Invoke-WebRequest -Uri "$script:base/api/auth/login" -Method Post -UseBasicParsing -SessionVariable s `
        -ContentType 'application/json; charset=utf-8' -Body ('{"username":"' + $user + '","password":"123456"}') | Out-Null
    return $s
}

# ---------- load UTF-8 data ----------
$titles = @{}
foreach ($line in [System.IO.File]::ReadAllLines("$dir\titles.txt", [System.Text.Encoding]::UTF8)) {
    $p = $line.Split('|'); $titles[$p[0]] = $p[1]
}

# ---------- Phase A: logins ----------
$teacher = Login 'teacher1'
$admin   = Login 'admin1'
$student = Login 'student1'

Write-Output "`n=== Part 1: Permission Boundary Matrix ==="

# Student role checks
$r = Api $student Get "$base/api/documents/my" $null
Step 'student GET /documents/my -> A0002' ($r.code -eq 'A0002') ("code=$($r.code)") $null

$r = Api $student Post "$base/api/reviews/1" '{"approve":true}'
Step 'student POST /reviews -> A0002' ($r.code -eq 'A0002') ("code=$($r.code)") $null

$r = Api $student Get "$base/api/documents/all" $null
Step 'student GET /documents/all -> A0002' ($r.code -eq 'A0002') ("code=$($r.code)") $null

$r = Api $student Get "$base/api/records/all" $null
Step 'student GET /records/all -> A0002' ($r.code -eq 'A0002') ("code=$($r.code)") $null

$r = Api $student Get "$base/api/feedbacks/all" $null
Step 'student GET /feedbacks/all -> A0002' ($r.code -eq 'A0002') ("code=$($r.code)") $null

$r = Api $student Post "$base/api/documents/1/offline" '{}'
Step 'student POST offline -> A0002' ($r.code -eq 'A0002') ("code=$($r.code)") $null

$r = Api $student Post "$base/api/feedbacks/1/review" '{"result":"confirmed"}'
Step 'student POST feedback review -> A0002' ($r.code -eq 'A0002') ("code=$($r.code)") $null

# Teacher role checks (teacher cannot do admin-only actions)
$r = Api $teacher Post "$base/api/reviews/1" '{"approve":true}'
Step 'teacher POST /reviews -> A0002' ($r.code -eq 'A0002') ("code=$($r.code)") $null

$r = Api $teacher Get "$base/api/documents/all" $null
Step 'teacher GET /documents/all -> A0002' ($r.code -eq 'A0002') ("code=$($r.code)") $null

$r = Api $teacher Post "$base/api/documents/1/offline" '{}'
Step 'teacher POST offline -> A0002' ($r.code -eq 'A0002') ("code=$($r.code)") $null

$r = Api $teacher Post "$base/api/feedbacks/1/review" '{"result":"confirmed"}'
Step 'teacher POST feedback review -> A0002' ($r.code -eq 'A0002') ("code=$($r.code)") $null

$r = Api $teacher Post "$base/api/qa/ask" '{"question":"test"}'
Step 'teacher POST /qa/ask -> A0002' ($r.code -eq 'A0002') ("code=$($r.code)") $null

# Teacher CAN access records/all and feedbacks/all
$r = Api $teacher Get "$base/api/records/all" $null
Step 'teacher GET /records/all -> OK' ($r.code -eq 'OK') ("code=$($r.code)") $null

$r = Api $teacher Get "$base/api/feedbacks/all" $null
Step 'teacher GET /feedbacks/all -> OK' ($r.code -eq 'OK') ("code=$($r.code)") $null

# Unauthenticated access check
$r = Api $null Get "$base/api/documents/my" $null
Step 'unauth GET /documents/my -> A0001' ($r.code -eq 'A0001') ("code=$($r.code)") $null

Write-Output "`n=== Part 2: Document Status Transition Matrix ==="

# Create a draft document for transition testing
$title = $titles['stack.md']
$up = Upload $teacher "$dir\stack.md" $title
$docId = $up.data.id
Step 'create draft doc for transition tests' ($up.code -eq 'OK') ("id=$docId status=$($up.data.status)") $null

# Invalid: draft -> offline (only published can offline)
$r = Api $admin Post "$base/api/documents/$docId/offline" '{}'
Step 'invalid: draft -> offline -> B0105' ($r.code -eq 'B0105') ("code=$($r.code)") $null

# Invalid: draft -> approve (only pending can be reviewed)
$r = Api $admin Post "$base/api/reviews/$docId" '{"approve":true}'
Step 'invalid: draft -> approve -> B0108' ($r.code -eq 'B0108') ("code=$($r.code)") $null

# Valid: draft -> pending
$r = Api $teacher Post "$base/api/documents/$docId/submit" '{}'
Step 'valid: draft -> pending' ($r.code -eq 'OK' -and $r.data.status -eq 'pending') ("status=$($r.data.status)") $null

# Invalid: pending -> submit (duplicate submit)
$r = Api $teacher Post "$base/api/documents/$docId/submit" '{}'
Step 'invalid: pending -> submit -> B0104' ($r.code -eq 'B0104') ("code=$($r.code)") $null

# Invalid: pending -> offline
$r = Api $admin Post "$base/api/documents/$docId/offline" '{}'
Step 'invalid: pending -> offline -> B0105' ($r.code -eq 'B0105') ("code=$($r.code)") $null

# Valid: pending -> rejected (need reason)
$r = Api $admin Post "$base/api/reviews/$docId" '{"approve":false,"reason":"test reject reason"}'
Step 'valid: pending -> rejected' ($r.code -eq 'OK' -and $r.data.status -eq 'rejected') ("status=$($r.data.status)") $null

# Invalid: rejected -> offline
$r = Api $admin Post "$base/api/documents/$docId/offline" '{}'
Step 'invalid: rejected -> offline -> B0105' ($r.code -eq 'B0105') ("code=$($r.code)") $null

# Invalid: rejected -> submit (only draft can submit)
$r = Api $teacher Post "$base/api/documents/$docId/submit" '{}'
Step 'invalid: rejected -> submit -> B0104' ($r.code -eq 'B0104') ("code=$($r.code)") $null

# Valid: rejected -> pending (resubmit with new file)
$r = Resubmit $teacher $docId "$dir\stack.md" $titles['stack.md']
Step 'valid: rejected -> pending (resubmit)' ($r.code -eq 'OK' -and $r.data.status -eq 'pending') ("status=$($r.data.status)") $null

# Valid: pending -> parsing (approve)
$r = Api $admin Post "$base/api/reviews/$docId" '{"approve":true}'
Step 'valid: pending -> parsing (approve)' ($r.code -eq 'OK' -and $r.data.status -eq 'parsing') ("status=$($r.data.status)") $null

# Wait for async parse to published
$published = $false
$deadline = (Get-Date).AddSeconds(90)
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 3
    $vo = Api $admin Get "$base/api/documents/all" $null
    $d = @($vo.data | Where-Object { $_.id -eq $docId })[0]
    if ($d -and $d.status -eq 'published') { $published = $true; break }
}
Step 'valid: parsing -> published (async parse)' $published '' $null

# Invalid: published -> submit
$r = Api $teacher Post "$base/api/documents/$docId/submit" '{}'
Step 'invalid: published -> submit -> B0104' ($r.code -eq 'B0104') ("code=$($r.code)") $null

# Invalid: published -> approve
$r = Api $admin Post "$base/api/reviews/$docId" '{"approve":true}'
Step 'invalid: published -> approve -> B0108' ($r.code -eq 'B0108') ("code=$($r.code)") $null

# Valid: published -> offline
$r = Api $admin Post "$base/api/documents/$docId/offline" '{}'
Step 'valid: published -> offline' ($r.code -eq 'OK' -and $r.data.status -eq 'offline') ("status=$($r.data.status)") $null

# Invalid: offline -> submit
$r = Api $teacher Post "$base/api/documents/$docId/submit" '{}'
Step 'invalid: offline -> submit -> B0104' ($r.code -eq 'B0104') ("code=$($r.code)") $null

# Invalid: offline -> approve
$r = Api $admin Post "$base/api/reviews/$docId" '{"approve":true}'
Step 'invalid: offline -> approve -> B0108' ($r.code -eq 'B0108') ("code=$($r.code)") $null

# Valid: offline -> parsing -> published (republish)
$r = Api $admin Post "$base/api/documents/$docId/republish" '{}'
Step 'valid: offline -> parsing (republish)' ($r.code -eq 'OK' -and $r.data.status -eq 'parsing') ("status=$($r.data.status)") $null

$published2 = $false
$deadline = (Get-Date).AddSeconds(90)
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 3
    $vo = Api $admin Get "$base/api/documents/all" $null
    $d = @($vo.data | Where-Object { $_.id -eq $docId })[0]
    if ($d -and $d.status -eq 'published') { $published2 = $true; break }
}
Step 'valid: republish parsing -> published' $published2 '' $null

# Valid: published -> deleted
$r = Api $admin Post "$base/api/documents/$docId/delete" '{}'
Step 'valid: published -> deleted' ($r.code -eq 'OK' -and $r.data.deleted -eq $true) ("deleted=$($r.data.deleted)") $null

# Invalid: deleted -> any operation
$r = Api $admin Post "$base/api/documents/$docId/offline" '{}'
Step 'invalid: deleted -> offline -> B0105' ($r.code -eq 'B0105') ("code=$($r.code)") $null

$r = Api $admin Post "$base/api/documents/$docId/delete" '{}'
Step 'invalid: deleted -> delete again -> B0105' ($r.code -eq 'B0105') ("code=$($r.code)") $null

Write-Output "`n=== Part 3: Concurrent Review ==="

# Create a doc and submit for concurrent review test
$up2 = Upload $teacher "$dir\graph.md" $titles['graph.md']
$concId = $up2.data.id
Api $teacher Post "$base/api/documents/$concId/submit" '{}' | Out-Null

# Extract JSESSIONID cookies from two admin sessions for concurrent requests
$adminA = Login 'admin1'
$adminB = Login 'admin1'

# Get JSESSIONID value for each session
function Get-JSessionId($sess) {
    $cookies = $sess.Cookies.GetCookies($base)
    foreach ($c in $cookies) {
        if ($c.Name -eq 'JSESSIONID') { return $c.Value }
    }
    return $null
}

$jsessA = Get-JSessionId $adminA
$jsessB = Get-JSessionId $adminB

# Fire two concurrent approve requests using HttpClient with CookieContainer in jobs
$concurrentScript = {
    param($base, $docId, $jsessionId)
    Add-Type -AssemblyName System.Net.Http
    $handler = New-Object System.Net.Http.HttpClientHandler
    $cookie = New-Object System.Net.Cookie('JSESSIONID', $jsessionId, '/', 'localhost')
    $handler.CookieContainer.Add($cookie)
    $client = New-Object System.Net.Http.HttpClient($handler)
    $client.Timeout = [TimeSpan]::FromSeconds(30)
    try {
        $content = New-Object System.Net.Http.StringContent('{"approve":true}', [System.Text.Encoding]::UTF8, 'application/json')
        $resp = $client.PostAsync("$base/api/reviews/$docId", $content).GetAwaiter().GetResult()
        $rb = $resp.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        return ($rb | ConvertFrom-Json).code
    } catch {
        return 'ERROR'
    } finally { $client.Dispose() }
}

$job1 = Start-Job -ScriptBlock $concurrentScript -ArgumentList $base, $concId, $jsessA
$job2 = Start-Job -ScriptBlock $concurrentScript -ArgumentList $base, $concId, $jsessB

Wait-Job $job1, $job2 | Out-Null
$code1 = Receive-Job $job1
$code2 = Receive-Job $job2
Remove-Job $job1, $job2

# One should be OK, the other B0108 (concurrent conflict)
$oneOk = ($code1 -eq 'OK' -or $code2 -eq 'OK')
$oneConflict = ($code1 -eq 'B0108' -or $code2 -eq 'B0108')
Step "concurrent review: one OK one B0108 (got $code1 / $code2)" ($oneOk -and $oneConflict) '' $null

Write-Output "`n=== Part 4: Reject Reason Required ==="

$up3 = Upload $teacher "$dir\draft.md" $titles['draft.md']
$rejId = $up3.data.id
Api $teacher Post "$base/api/documents/$rejId/submit" '{}' | Out-Null

# Reject without reason -> B0107
$r = Api $admin Post "$base/api/reviews/$rejId" '{"approve":false}'
Step 'reject without reason -> B0107' ($r.code -eq 'B0107') ("code=$($r.code)") $null

# Reject with empty reason -> B0107
$r = Api $admin Post "$base/api/reviews/$rejId" '{"approve":false,"reason":"   "}'
Step 'reject with empty reason -> B0107' ($r.code -eq 'B0107') ("code=$($r.code)") $null

# Reject with reason -> rejected
$r = Api $admin Post "$base/api/reviews/$rejId" '{"approve":false,"reason":"content not suitable"}'
Step 'reject with reason -> rejected' ($r.code -eq 'OK' -and $r.data.status -eq 'rejected') ("status=$($r.data.status)") $null

Write-Output "`n=== Part 5: Self-Review Prevention ==="

$up4 = Upload $teacher "$dir\stack.md" $titles['stack.md']
$selfId = $up4.data.id
Api $teacher Post "$base/api/documents/$selfId/submit" '{}' | Out-Null

# Teacher (uploader) tries to review own doc
$r = Api $teacher Post "$base/api/reviews/$selfId" '{"approve":true}'
Step 'teacher cannot review own doc -> A0002' ($r.code -eq 'A0002') ("code=$($r.code)") $null

# Cleanup: approve and delete
Api $admin Post "$base/api/reviews/$selfId" '{"approve":true}' | Out-Null
Start-Sleep -Seconds 5
Api $admin Post "$base/api/documents/$selfId/delete" '{}' | Out-Null

# ---------- summary ----------
$results | ConvertTo-Json -Depth 6 | Out-File "$dir\results\e2e-m6-result.json" -Encoding utf8
Write-Output ("`nSUMMARY: " + $(if ($fail -eq 0) { 'ALL PASS' } else { "$fail FAILED" }))
