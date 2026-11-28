# M6 RAG evaluation: run 6 questions, record answer_type, sources, answer preview
$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8080'
$dir  = 'C:\Users\Administrator\Desktop\doc-rag-system-workspace\doc-rag-system\test-corpus-build'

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

function Login([string]$user) {
    Invoke-WebRequest -Uri "$script:base/api/auth/login" -Method Post -UseBasicParsing -SessionVariable s `
        -ContentType 'application/json; charset=utf-8' -Body ('{"username":"' + $user + '","password":"123456"}') | Out-Null
    return $s
}

$student = Login 'student1'
$questions = [System.IO.File]::ReadAllLines("$dir\questions.txt", [System.Text.Encoding]::UTF8) | Where-Object { $_.Trim() }

$results = @()
foreach ($q in $questions) {
    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    $body = '{"question":"' + ($q -replace '"','\"') + '"}'
    $r = Api $student Post "$base/api/qa/ask" $body
    $sw.Stop()
    $srcList = @()
    foreach ($s in $r.data.sources) {
        $srcList += "$($s.docTitle)·$($s.location)"
    }
    $ansPreview = ''
    if ($r.data.answer) {
        $ansPreview = $r.data.answer.Substring(0, [Math]::Min(80, $r.data.answer.Length))
    } else {
        $ansPreview = $r.data.message
    }
    $obj = [ordered]@{
        question = $q
        answerType = $r.data.answerType
        elapsedMs = $sw.ElapsedMilliseconds
        sourceCount = @($r.data.sources).Count
        sources = ($srcList -join '; ')
        answerPreview = $ansPreview
        recordId = $r.data.recordId
        recordSaved = $r.data.recordSaved
    }
    $results += $obj
    Write-Output ("Q: {0}" -f $q)
    Write-Output ("  type={0} ms={1} srcs={2} recordSaved={3}" -f $r.data.answerType, $sw.ElapsedMilliseconds, @($r.data.sources).Count, $r.data.recordSaved)
    Write-Output ("  sources: {0}" -f ($srcList -join '; '))
    Write-Output ("  answer: {0}" -f $ansPreview)
    Write-Output ""
}

$results | ConvertTo-Json -Depth 4 | Out-File "$dir\results\e2e-m6-eval-result.json" -Encoding utf8
Write-Output "Results saved to results/e2e-m6-eval-result.json"
