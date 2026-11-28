# M6 RAG evaluation setup: ensure all 4 test corpus docs are published
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http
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
    Invoke-WebRequest -Uri "$script:base/api/auth/login" -Method Post -UseBasicParsing -SessionVariable s `
        -ContentType 'application/json; charset=utf-8' -Body ('{"username":"' + $user + '","password":"123456"}') | Out-Null
    return $s
}

$titles = @{}
foreach ($line in [System.IO.File]::ReadAllLines("$dir\titles.txt", [System.Text.Encoding]::UTF8)) {
    $p = $line.Split('|'); $titles[$p[0]] = $p[1]
}

$teacher = Login 'teacher1'
$admin   = Login 'admin1'

# Check which corpus docs are already published
$all = Api $admin Get "$base/api/documents/all" $null
$existingTitles = @{}
foreach ($d in $all.data) {
    if ($d.status -eq 'published' -and $d.deleted -ne $true) {
        $existingTitles[$d.title] = $true
    }
}

$needed = @('sort.docx', 'search.pptx')
foreach ($fname in $needed) {
    $title = $titles[$fname]
    if ($existingTitles.ContainsKey($title)) {
        Write-Output "Already published: $title"
        continue
    }
    Write-Output "Uploading: $title"
    $up = Upload $teacher "$dir\$fname" $title
    if ($up.code -ne 'OK') { Write-Output "Upload failed: $($up.code)"; continue }
    $docId = $up.data.id
    Api $teacher Post "$base/api/documents/$docId/submit" '{}' | Out-Null
    $rv = Api $admin Post "$base/api/reviews/$docId" '{"approve":true}'
    Write-Output "  Approved: $($rv.code) status=$($rv.data.status)"
    # Wait for published
    $published = $false
    $deadline = (Get-Date).AddSeconds(90)
    while ((Get-Date) -lt $deadline) {
        Start-Sleep -Seconds 3
        $vo = Api $admin Get "$base/api/documents/all" $null
        $d = @($vo.data | Where-Object { $_.id -eq $docId })[0]
        if ($d -and $d.status -eq 'published') { $published = $true; break }
    }
    Write-Output "  Published: $published"
}

Write-Output "`nFinal published documents:"
$all2 = Api $admin Get "$base/api/documents/all" $null
foreach ($d in $all2.data) {
    if ($d.status -eq 'published' -and $d.deleted -ne $true) {
        Write-Output "  id=$($d.id) title=$($d.title)"
    }
}
