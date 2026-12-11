#Requires -Version 7.0
# Run against a local test stack. Each run creates a new synthetic user and log row.
$ErrorActionPreference = 'Stop'

function Invoke-TestPost {
    param([string]$Url, [hashtable]$Body, [int]$Expected, [hashtable]$Headers = @{})

    $response = Invoke-WebRequest -Method Post -Uri $Url -ContentType 'application/json' `
        -Body ($Body | ConvertTo-Json -Compress) -Headers $Headers -SkipHttpErrorCheck `
        -NoProxy -TimeoutSec 15
    if ($response.StatusCode -ne $Expected) {
        throw "POST $Url returned $($response.StatusCode), expected $Expected"
    }
    if ($Expected -eq 200) {
        return ($response.Content | ConvertFrom-Json)
    }
}

$auth = 'http://127.0.0.1:8080/api'
$transform = 'http://127.0.0.1:8081/api/transform'
$email = "smoke-$([guid]::NewGuid())@example.com"
$credentials = @{ email = $email; password = [guid]::NewGuid().ToString() }
$request = @{ text = 'hello' }

Invoke-TestPost $transform $request 403
Invoke-TestPost $transform $request 403 @{ 'X-Internal-Token' = 'incorrect' }
Invoke-TestPost "$auth/process" $request 401
Invoke-TestPost "$auth/auth/register" $credentials 201
$login = Invoke-TestPost "$auth/auth/login" $credentials 200
if (!$login.token) { throw 'Login returned no token' }
$headers = @{ Authorization = "Bearer $($login.token)" }
$processed = Invoke-TestPost "$auth/process" $request 200 $headers
if ($processed.result -cne 'HELLO') { throw 'Unexpected transform result' }
Write-Host 'Passed: registration, login, protected processing and rejected unauthorized requests.'
$email
