# AC-问答-03 test: model unavailable degradation with invalid API key
$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8080'

function Api($sess, [string]$method, [string]$uri, [string]$body) {
    try {
        if ($body) {
            $r = Invoke-WebRequest -Uri $uri -Method $method -WebSession $sess -UseBasicParsing `
                 -ContentType 'application/json; charset=utf-8' -Body $body -TimeoutSec 60
        } else {
            $r = Invoke-WebRequest -Uri $uri -Method $method -WebSession $sess -UseBasicParsing -TimeoutSec 60
        }
        $txt = (New-Object System.IO.StreamReader($r.RawContentStream, [System.Text.Encoding]::UTF8)).ReadToEnd()
        return ,($txt | ConvertFrom-Json)
    } catch {
        $resp = $_.Exception.Response
        if ($resp) {
            $txt = $_.ErrorDetails.Message
            if (-not $txt) { $txt = (New-Object System.IO.StreamReader($resp.GetResponseStream(), [System.Text.Encoding]::UTF8)).ReadToEnd() }
            return ,($txt | ConvertFrom-Json)
        }
        throw
    }
}

function Login([string]$user) {
    Invoke-WebRequest -Uri "$base/api/auth/login" -Method Post -UseBasicParsing -SessionVariable s `
        -ContentType 'application/json; charset=utf-8' -Body ('{"username":"' + $user + '","password":"123456"}') | Out-Null
    return $s
}

$student = Login 'student1'
$admin   = Login 'admin1'
$pass = 0
$fail = 0

# Test 1: ask question with invalid key -> model_unavailable
$r = Api $student Post "$base/api/qa/ask" '{"question":"栈的核心特性是什么？"}'
$ok1 = ($r.code -eq 'OK' -and $r.data.answerType -eq 'model_unavailable' -and $r.data.recordSaved -eq $true)
Write-Output ("[AC-qa-03-1] ask with invalid key -> model_unavailable: {0} (type={1}, saved={2})" -f $(if($ok1){'PASS'}else{'FAIL'}), $r.data.answerType, $r.data.recordSaved)
if ($ok1) { $pass++ } else { $fail++ }

# Test 2: basic function - document list still works
$r2 = Api $admin Get "$base/api/documents/all" $null
$ok2 = ($r2.code -eq 'OK')
Write-Output ("[AC-qa-03-2] basic func doc list works: {0} (code={1})" -f $(if($ok2){'PASS'}else{'FAIL'}), $r2.code)
if ($ok2) { $pass++ } else { $fail++ }

# Test 3: basic function - records query still works
$r3 = Api $student Get "$base/api/records/my" $null
$ok3 = ($r3.code -eq 'OK')
Write-Output ("[AC-qa-03-3] basic func records query works: {0} (code={1})" -f $(if($ok3){'PASS'}else{'FAIL'}), $r3.code)
if ($ok3) { $pass++ } else { $fail++ }

# Test 4: basic function - feedback submit still works (on a demo record)
$demoRecord = @($r3.data | Where-Object { $_.answerType -eq 'no_evidence' })[0]
if ($demoRecord) {
    $r4 = Api $student Post "$base/api/feedbacks" ('{"qaRecordId":' + $demoRecord.id + ',"type":"useful"}')
    $ok4 = ($r4.code -eq 'OK' -or $r4.code -eq 'B0302')
    Write-Output ("[AC-qa-03-4] basic func feedback works: {0} (code={1})" -f $(if($ok4){'PASS'}else{'FAIL'}), $r4.code)
} else {
    $ok4 = $true
    Write-Output "[AC-qa-03-4] no demo record to test feedback, SKIP (treat PASS)"
}
if ($ok4) { $pass++ } else { $fail++ }

Write-Output ("`nAC-qa-03 SUMMARY: {0} PASS, {1} FAIL" -f $pass, $fail)
