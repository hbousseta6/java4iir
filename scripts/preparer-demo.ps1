param([ValidateRange(1024, 65535)][int]$Port = 3309)

$ErrorActionPreference = 'Stop'
$demoProjectRoot = Split-Path -Parent $PSScriptRoot
$demoEnvPath = Join-Path $demoProjectRoot '.env.demo'
$demoConfigPath = Join-Path $demoProjectRoot 'application.demo.properties'
$demoUtf8 = New-Object System.Text.UTF8Encoding($false)

# Reutiliser le secret local lors des lancements suivants (volume persistant).
if (Test-Path -LiteralPath $demoEnvPath) {
    $demoLines = [IO.File]::ReadAllLines($demoEnvPath)
    $demoPasswordLine = @($demoLines | Where-Object { $_.StartsWith('DENTALSOFT_DEMO_ROOT_PASSWORD=') })
    if ($demoPasswordLine.Count -ne 1) { throw 'Secret absent ou duplique dans .env.demo.' }
    $demoPassword = $demoPasswordLine[0].Substring('DENTALSOFT_DEMO_ROOT_PASSWORD='.Length)
    if ([string]::IsNullOrWhiteSpace($demoPassword)) { throw 'Secret MySQL de demonstration vide.' }
    if (-not $PSBoundParameters.ContainsKey('Port')) {
        $demoPortLine = @($demoLines | Where-Object { $_.StartsWith('DENTALSOFT_DEMO_PORT=') })
        if ($demoPortLine.Count -eq 1) { $Port = [int]$demoPortLine[0].Split('=')[1] }
    }
} else {
    if (Test-Path -LiteralPath $demoConfigPath) { throw 'Configuration demo presente sans .env.demo : verifier le secret existant.' }
    $demoBytes = New-Object byte[] 24
    $demoRng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $demoRng.GetBytes($demoBytes) } finally { $demoRng.Dispose() }
    $demoPassword = [BitConverter]::ToString($demoBytes).Replace('-', '')
}

$demoEnvironment = "DENTALSOFT_DEMO_ROOT_PASSWORD=$demoPassword`nDENTALSOFT_DEMO_PORT=$Port`n"
$demoExample = Join-Path $demoProjectRoot 'src/main/resources/application.properties.example'
$demoProperties = [IO.File]::ReadAllText($demoExample)
$demoUrl = "jdbc:mysql://127.0.0.1:$Port/dental_ops_db?allowPublicKeyRetrieval=true&useSSL=false"
foreach ($demoPair in @(@('dataSource.url', $demoUrl), @('dataSource.user', 'root'), @('dataSource.pass', $demoPassword))) {
    $demoPattern = '(?m)^' + [regex]::Escape($demoPair[0]) + '=.*$'
    if (-not [regex]::IsMatch($demoProperties, $demoPattern)) { throw ('Cle absente du modele : ' + $demoPair[0]) }
    $demoProperties = [regex]::Replace($demoProperties, $demoPattern, $demoPair[0] + '=' + $demoPair[1])
}
[IO.File]::WriteAllText($demoEnvPath, $demoEnvironment, $demoUtf8)
[IO.File]::WriteAllText($demoConfigPath, $demoProperties, $demoUtf8)
Write-Output "Configuration de demonstration prete sur 127.0.0.1:$Port. Secret conserve dans les fichiers locaux ignores par Git."
