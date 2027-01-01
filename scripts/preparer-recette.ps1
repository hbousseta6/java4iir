$ErrorActionPreference = 'Stop'
$racineProjet = Split-Path -Parent $PSScriptRoot
Push-Location $racineProjet
try {
    $configurationDemo = Join-Path $racineProjet 'application.demo.properties'
    if (-not (Test-Path -LiteralPath $configurationDemo)) {
        throw 'Preparez la demonstration avec scripts/preparer-demo.ps1 puis demarrez son conteneur MySQL.'
    }
    $configuration = [IO.File]::ReadAllText($configurationDemo)
    $urlDemo = 'jdbc:mysql://127.0.0.1:3309/dental_ops_db'
    if (-not $configuration.Contains($urlDemo)) {
        throw 'La recette exige la demonstration locale sur 127.0.0.1:3309.'
    }
    # Le secret reste dans un fichier local ignore par Git, jamais dans la commande.
    $configuration = $configuration.Replace($urlDemo, 'jdbc:mysql://127.0.0.1:3309/dentalsoft_recette_test')
    [IO.File]::WriteAllText((Join-Path $racineProjet 'application.recette.properties'), $configuration,
        (New-Object System.Text.UTF8Encoding($false)))

    $commandeMysql = 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD exec mysql -uroot --batch --skip-column-names --default-character-set=utf8mb4'
    $encodageAvant = $OutputEncoding
    try {
        $OutputEncoding = New-Object System.Text.UTF8Encoding($false)
        $verification = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='dentalsoft_recette_test';"
        $nombre = $verification | docker exec -i dentalsoft_demo_mysql sh -c $commandeMysql
        if ($LASTEXITCODE -ne 0) { throw 'Le conteneur dentalsoft_demo_mysql doit etre demarre et accessible.' }
        if ([int]$nombre -eq 0) {
            $fichiers = @('src/main/resources/sql/schema.sql', 'src/main/resources/sql/seed.sql', 'database/demo/catalogue_e2e.sql')
            $scripts = foreach ($fichier in $fichiers) {
                [IO.File]::ReadAllText((Join-Path $racineProjet $fichier)).Replace('dental_ops_db', 'dentalsoft_recette_test')
            }
            ($scripts -join "`n") | docker exec -i dentalsoft_demo_mysql sh -c $commandeMysql
            if ($LASTEXITCODE -ne 0) { throw 'Initialisation de la base de recette echouee.' }
            Write-Host 'Base de recette initialisee : dentalsoft_recette_test.'
        } elseif ([int]$nombre -in @(25,50)) {
            Write-Host 'Base de recette existante conservee, sans purge.'
        } else {
            throw 'Schema de recette incomplet : verifier la base jetable sans modifier la demonstration.'
        }
        if ([int]$nombre -in @(0,25)) {
            $v12 = [IO.File]::ReadAllText((Join-Path $racineProjet 'database/migrations/V12__role_administrateur.sql')).Replace('dental_ops_db','dentalsoft_recette_test')
            $v12 | docker exec -i dentalsoft_demo_mysql sh -c $commandeMysql
            if ($LASTEXITCODE -ne 0) { throw 'Migration de recette V12 en echec.' }
            $v13 = [IO.File]::ReadAllText((Join-Path $racineProjet 'database/migrations/V13__multi_cabinets.sql'))
            ("USE dentalsoft_recette_test;`n" + $v13) | docker exec -i dentalsoft_demo_mysql sh -c $commandeMysql
            if ($LASTEXITCODE -ne 0) { throw 'Migration de recette V13 en echec.' }
        }
    } finally { $OutputEncoding = $encodageAvant }
    Write-Host 'Configuration locale prete. La base de demonstration dental_ops_db est conservee.'
} finally { Pop-Location }
