# cosine score diagnosis: 6 questions x all indexed segments
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Net.Http
$dir = 'C:\Users\Administrator\Desktop\doc-rag-system-workspace\doc-rag-system\test-corpus-build'
$key = $env:GLM_API_KEY
if (-not $key) { Write-Error '缺少环境变量 GLM_API_KEY（智谱 API Key），请先设置后重试'; exit 1 }

$idx = Get-Content "$dir\..\backend\vector-store\index.json" -Raw -Encoding UTF8 | ConvertFrom-Json
$questions = [System.IO.File]::ReadAllLines("$dir\questions.txt", [System.Text.Encoding]::UTF8) | Where-Object { $_.Trim() }

function Embed([string[]]$texts) {
    $body = @{ model = 'embedding-3'; input = $texts; dimensions = 1024 } | ConvertTo-Json -Depth 4
    $r = Invoke-WebRequest -Uri 'https://open.bigmodel.cn/api/paas/v4/embeddings' -Method Post `
         -Headers @{ Authorization = "Bearer $key" } -ContentType 'application/json; charset=utf-8' `
         -Body ([System.Text.Encoding]::UTF8.GetBytes($body)) -UseBasicParsing -TimeoutSec 60
    $sr = New-Object System.IO.StreamReader($r.RawContentStream, [System.Text.Encoding]::UTF8)
    $j = ($sr.ReadToEnd() | ConvertFrom-Json)
    $out = @{}
    foreach ($d in $j.data) { $out[[int]$d.index] = [double[]]$d.embedding }
    return $out
}

$qvec = Embed $questions
$matrix = New-Object 'double[,]' $questions.Count, $idx.Count
for ($qi = 0; $qi -lt $questions.Count; $qi++) {
    for ($si = 0; $si -lt $idx.Count; $si++) {
        $v = $idx[$si].vector; $dot = 0.0; $a2 = 0.0; $b2 = 0.0
        for ($i = 0; $i -lt $v.Count; $i++) {
            $dot += $qvec[$qi][$i] * $v[$i]; $a2 += $qvec[$qi][$i] * $qvec[$qi][$i]; $b2 += $v[$i] * $v[$i]
        }
        $matrix[$qi, $si] = $dot / [Math]::Sqrt($a2 * $b2)
    }
}
for ($qi = 0; $qi -lt $questions.Count; $qi++) {
    $pairs = for ($si = 0; $si -lt $idx.Count; $si++) { [pscustomobject]@{ s = $matrix[$qi, $si]; loc = $idx[$si].location; doc = $idx[$si].docTitle } }
    $top = $pairs | Sort-Object s -Descending | Select-Object -First 5
    $line = ($top | ForEach-Object { '{0:F3} {1}' -f $_.s, $_.loc }) -join ' | '
    Write-Output ("Q{0}: {1}" -f ($qi + 1), $line)
}
