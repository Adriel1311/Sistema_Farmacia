# Fix Java and Maven PATH issues

Write-Host "=== Corrigiendo JAVA_HOME y PATH ==="

# 1. Agregar Java al PATH de usuario
$javaBin = "C:\Program Files\Eclipse Adoptium\jdk-17.0.10+7\bin"
$currentPath = [Environment]::GetEnvironmentVariable('Path', 'User')
if ($currentPath -notlike "*$javaBin*") {
    [Environment]::SetEnvironmentVariable('Path', $currentPath + ';' + $javaBin, 'User')
    Write-Host "[OK] Java agregado al PATH: $javaBin"
} else {
    Write-Host "[OK] Java ya estaba en PATH"
}

# 2. Corregir Maven PATH (usar el correcto en tu perfil)
$correctMaven = "C:\Users\User\apache-maven-3.9.6\bin"
$newPath = ($currentPath -split ';' | Where-Object { $_ -notlike '*apache-maven-3.9.6*' }) -join ';'
if ($newPath -notlike "*$correctMaven*") {
    $newPath += ";" + $correctMaven
    [Environment]::SetEnvironmentVariable('Path', $newPath, 'User')
    Write-Host "[OK] Maven PATH corregido: $correctMaven"
} else {
    Write-Host "[OK] Maven PATH ya era correcto"
}

# 3. Verificar JAVA_HOME (machine level ya está bien)
$javaHome = [Environment]::GetEnvironmentVariable('JAVA_HOME', 'Machine')
if (-not $javaHome) {
    [Environment]::SetEnvironmentVariable('JAVA_HOME', 'C:\Program Files\Eclipse Adoptium\jdk-17.0.10+7', 'Machine')
    Write-Host "[OK] JAVA_HOME configurado a nivel máquina"
} else {
    Write-Host "[OK] JAVA_HOME ya configurado: $javaHome"
}

Write-Host ""
Write-Host "=== LISTO ==="
Write-Host "AHORA: Cierra ESTA terminal y abre una NUEVA"
Write-Host "Luego verifica: java -version && mvn -version"