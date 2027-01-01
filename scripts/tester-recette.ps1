$ErrorActionPreference = 'Stop'
$racineProjet = Split-Path -Parent $PSScriptRoot
Push-Location $racineProjet
try {
    & (Join-Path $PSScriptRoot 'preparer-recette.ps1')
    # Compilation Java 25 et copie des seules dependances du lanceur JUnit.
    $commandeBuild = 'mvn -B package && mkdir -p target/recette-deps && cp /root/.m2/repository/junit/junit/4.13.2/junit-4.13.2.jar target/recette-deps/ && cp /root/.m2/repository/org/hamcrest/hamcrest-core/1.3/hamcrest-core-1.3.jar target/recette-deps/'
    docker compose --profile build run --rm build sh -c $commandeBuild
    if ($LASTEXITCODE -ne 0) { throw 'Compilation ou tests unitaires en echec.' }
    # Swing et JDBC utilisent le Java local (25 ou plus) et le port publie sur Windows.
    java '-Ddentalsoft.config=application.recette.properties' -cp 'target/test-classes;target/DentalSoft.jar;target/recette-deps/*' org.junit.runner.JUnitCore ma.dental_ops.RecetteConsultationFactureIT ma.dental_ops.AdministrationIT ma.dental_ops.UtilisateurRepositoryProfileIT
    if ($LASTEXITCODE -ne 0) { throw 'Echec de la recette MySQL : consulter les erreurs JUnit ci-dessus.' }
} finally { Pop-Location }
