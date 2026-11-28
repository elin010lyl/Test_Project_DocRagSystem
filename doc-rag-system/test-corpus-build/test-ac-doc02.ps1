# Supplementary test for AC-doc-02 (25MB upload rejected, no record created)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http
$base = 'http://localhost:8080'

Invoke-WebRequest -Uri "$base/api/auth/login" -Method Post -UseBasicParsing -SessionVariable s `
    -ContentType 'application/json; charset=utf-8' -Body '{"username":"teacher1","password":"123456"}' | Out-Null

function ListCount($sess) {
    $r = Invoke-WebRequest -Uri "$base/api/documents/my" -Method Get -WebSession $sess -UseBasicParsing
    $j = (New-Object System.IO.StreamReader($r.RawContentStream, [System.Text.Encoding]::UTF8)).ReadToEnd() | ConvertFrom-Json
    return @($j.data).Count
}

$before = ListCount $s
Write-Output ("documents before: " + $before)

# build 25MB dummy .docx (size check runs after format whitelist; extension .docx passes format check)
$big = 'C:\Users\Administrator\AppData\Local\Temp\oversize25.docx'
$fs = [System.IO.File]::Create($big)
$fs.SetLength(25MB)
$fs.Close()
Write-Output ("file size: " + (Get-Item $big).Length)

$handler = New-Object System.Net.Http.HttpClientHandler
$handler.CookieContainer = $s.Cookies
$client = New-Object System.Net.Http.HttpClient($handler)
$client.Timeout = [TimeSpan]::FromSeconds(60)
$content = New-Object System.Net.Http.MultipartFormDataContent
$bytes = [System.IO.File]::ReadAllBytes($big)
$fc = New-Object System.Net.Http.ByteArrayContent(,$bytes)
$fc.Headers.ContentType = [System.Net.Http.Headers.MediaTypeHeaderValue]::Parse('application/octet-stream')
$content.Add($fc, 'file', 'oversize25.docx')
$content.Add((New-Object System.Net.Http.StringContent('oversize test', [System.Text.Encoding]::UTF8)), 'title')
$resp = $client.PostAsync("$base/api/documents", $content).GetAwaiter().GetResult()
$rb = $resp.Content.ReadAsByteArrayAsync().GetAwaiter().GetResult()
$body = [System.Text.Encoding]::UTF8.GetString($rb)
$client.Dispose()
Write-Output ("HTTP status: " + [int]$resp.StatusCode)
Write-Output ("body: " + $body)

$after = ListCount $s
Write-Output ("documents after: " + $after)

$j = $body | ConvertFrom-Json
$ok = ($j.code -eq 'B0103' -and $after -eq $before)
Write-Output ("AC-doc-02: " + $(if ($ok) { 'PASS' } else { 'FAIL' }))
Remove-Item $big -Force
