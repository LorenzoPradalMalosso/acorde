[CmdletBinding()]
param(
    [Parameter(Mandatory)]
    [string]$Manifest,
    [uri]$ApiBase,
    [string]$Email,
    [guid]$OrganizationId,
    [switch]$ValidateOnly
)

$ErrorActionPreference = 'Stop'
$manifestPath = (Resolve-Path -LiteralPath $Manifest).ProviderPath
$json = [System.IO.File]::ReadAllText($manifestPath, [System.Text.Encoding]::UTF8)
$data = ConvertFrom-Json -InputObject $json
if ($data.schemaVersion -ne 1 -or [string]::IsNullOrWhiteSpace($data.batch) -or
    $null -eq $data.factors -or $data.factors.Count -lt 1 -or $data.factors.Count -gt 500) {
    throw 'O manifesto deve ter schemaVersion 1, batch e de 1 a 500 fatores.'
}
if ($ValidateOnly) {
    Write-Output "Manifesto legível. Lote $($data.batch) com $($data.factors.Count) fator(es)."
    return
}

if ($null -eq $ApiBase -or -not $ApiBase.IsAbsoluteUri -or $ApiBase.UserInfo -or $ApiBase.Query -or $ApiBase.Fragment -or
    ($ApiBase.Scheme -ne 'https' -and -not ($ApiBase.Scheme -eq 'http' -and $ApiBase.IsLoopback))) {
    throw 'Informe -ApiBase com o endereço HTTPS da API. HTTP é aceito apenas no loopback.'
}
if ([string]::IsNullOrWhiteSpace($Email)) { $Email = Read-Host 'E-mail do curador' }
$password = Read-Host 'Senha' -AsSecureString
$base = $ApiBase.AbsoluteUri.TrimEnd('/')
$loginBody = @{
    email = $Email
    password = [System.Net.NetworkCredential]::new('', $password).Password
}
if ($OrganizationId -ne [guid]::Empty) { $loginBody.organizationId = $OrganizationId.ToString() }

try {
    $loginJson = ConvertTo-Json -Compress -InputObject $loginBody
    $session = Invoke-RestMethod -Method Post -Uri "$base/api/auth/login" -MaximumRedirection 0 `
        -ContentType 'application/json; charset=utf-8' -Body ([System.Text.Encoding]::UTF8.GetBytes($loginJson))
} finally {
    $loginBody.Remove('password')
    Remove-Variable loginJson -ErrorAction SilentlyContinue
    $password.Dispose()
}
if ([string]::IsNullOrWhiteSpace($session.accessToken)) {
    throw 'O login não devolveu uma sessão. Se houver mais de uma organização, informe -OrganizationId.'
}
$credentials = @{ Authorization = "Bearer $($session.accessToken)" }
try {
    Invoke-RestMethod -Method Post -Uri "$base/api/factors/manage/imports" -MaximumRedirection 0 `
        -Headers $credentials -ContentType 'application/json; charset=utf-8' -Body ([System.Text.Encoding]::UTF8.GetBytes($json))
} finally {
    try {
        Invoke-RestMethod -Method Post -Uri "$base/api/auth/logout" -MaximumRedirection 0 -Headers $credentials | Out-Null
    } catch {
        Write-Warning 'A API não confirmou o encerramento da sessão de importação.'
    }
}
