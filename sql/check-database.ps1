$ErrorActionPreference = 'Stop'
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
if (-not (Test-Path -LiteralPath $mysql)) {
    throw '未找到 MySQL 8.0 客户端。请在 DataGrip 中执行相同的只读查询。'
}
$dbUser = Read-Host 'MySQL 用户名'
& $mysql --protocol=TCP -h 127.0.0.1 -P 3306 -u $dbUser -p --execute 'SELECT VERSION(), CURRENT_USER(); SHOW DATABASES LIKE ''inventory_management''; SHOW GRANTS;'
if ($LASTEXITCODE -ne 0) { throw 'MySQL 登录验证失败' }
