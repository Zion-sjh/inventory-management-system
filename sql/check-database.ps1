$ErrorActionPreference='Stop'
$dbUser=Read-Host 'MySQL 用户名'
$probe='inventory_permission_probe_'+[guid]::NewGuid().ToString('N')
& 'C:\Program Files\MySQL\MySQL Server 8.0in\mysql.exe' -h 127.0.0.1 -P 3306 -u $dbUser -p -e "SELECT VERSION(), CURRENT_USER(); CREATE DATABASE $probe; DROP DATABASE $probe;"
if ($LASTEXITCODE -ne 0) { throw '数据库登录或建库权限检查失败' }
Write-Host '数据库登录与建库权限验证通过'
