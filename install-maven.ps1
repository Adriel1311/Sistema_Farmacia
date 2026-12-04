$url = 'https://archive.apache.org/dist/maven/maven-3/3.9.6/binaries/apache-maven-3.9.6-bin.zip'
$dest = 'C:\apache-maven-3.9.6-bin.zip'

Write-Host 'Descargando Maven 3.9.6...'
Invoke-WebRequest -Uri $url -OutFile $dest -UseBasicParsing

Write-Host 'Descomprimiendo en C:\apache-maven-3.9.6...'
Expand-Archive -Path $dest -DestinationPath 'C:\' -Force

Write-Host 'Agregando al PATH del usuario...'
$mavenBin = 'C:\apache-maven-3.9.6\bin'
$currentPath = [Environment]::GetEnvironmentVariable('Path', 'User')
if ($currentPath -notlike '*apache-maven-3.9.6*') {
    [Environment]::SetEnvironmentVariable('Path', $currentPath + ';' + $mavenBin, 'User')
    Write-Host 'PATH actualizado correctamente.'
} else {
    Write-Host 'Ya estaba en PATH.'
}

Remove-Item $dest -Force
Write-Host 'Limpieza completada.'
Write-Host ''
Write-Host 'IMPORTANTE: Cierra ESTA terminal y abre una NUEVA.'
Write-Host 'Luego verifica con: mvn -version'