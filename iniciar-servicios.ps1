# Levanta los 4 microservicios y el gateway, cada uno en su propia ventana.
$raiz = $PSScriptRoot
$servicios = @(
    @{ nombre = "auth-usuarios (8081)"; carpeta = "servicios\auth-usuarios" },
    @{ nombre = "catalogo (8082)";      carpeta = "servicios\catalogo" },
    @{ nombre = "citas (8083)";         carpeta = "servicios\citas" },
    @{ nombre = "contacto (8084)";      carpeta = "servicios\contacto" },
    @{ nombre = "gateway (8080)";       carpeta = "servicios\gateway" }
)
foreach ($s in $servicios) {
    $ruta = Join-Path $raiz $s.carpeta
    $comando = "`$Host.UI.RawUI.WindowTitle = '$($s.nombre)'; Set-Location '$ruta'; .\mvnw.cmd spring-boot:run"
    Start-Process powershell -ArgumentList "-NoExit", "-Command", $comando
}
Write-Host "Se abrieron 5 ventanas. Espera 30-60 segundos a que todas digan 'Started'."