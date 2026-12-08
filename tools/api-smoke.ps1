# Проверка серверного API "вживую": сервер должен быть запущен на 127.0.0.1:8080.
# Скрипт создаёт временные данные и удаляет их в конце (SQL-очистка).

$ErrorActionPreference = 'Stop'
$Base = 'http://127.0.0.1:8080/api'
$script:failed = 0

function Call($method, $path, $body = $null, $token = $null) {
    $headers = @{}
    if ($token) { $headers['Authorization'] = "Bearer $token" }
    $params = @{ Uri = "$Base$path"; Method = $method; Headers = $headers; UseBasicParsing = $true; TimeoutSec = 30 }
    if ($null -ne $body) {
        $params['ContentType'] = 'application/json; charset=utf-8'
        $params['Body'] = [Text.Encoding]::UTF8.GetBytes(($body | ConvertTo-Json -Depth 6 -Compress))
    }
    try {
        $r = Invoke-WebRequest @params
        return [pscustomobject]@{ Status = [int]$r.StatusCode; Body = $r.Content; Raw = $r }
    } catch {
        $resp = $_.Exception.Response
        $code = [int]$resp.StatusCode
        $reader = New-Object IO.StreamReader($resp.GetResponseStream(), [Text.Encoding]::UTF8)
        $text = $reader.ReadToEnd()
        return [pscustomobject]@{ Status = $code; Body = $text; Raw = $null }
    }
}

function Check($name, $condition, $detail = '') {
    if ($condition) { Write-Output ("  ok   " + $name) }
    else { Write-Output ("  FAIL " + $name + "  " + $detail); $script:failed++ }
}

Write-Output '--- вход и права ---'
$r = Call GET '/auth/me'
Check 'без токена /auth/me -> 401' ($r.Status -eq 401) $r.Body

$r = Call POST '/auth/login' @{ login = 'admin'; password = 'wrong' }
Check 'неверный пароль -> 401' ($r.Status -eq 401) $r.Body

$r = Call POST '/auth/login' @{ login = 'admin'; password = 'admin123' }
$admin = $r.Body | ConvertFrom-Json
Check 'вход библиотекаря -> 200' ($r.Status -eq 200 -and $admin.user.role -eq 'LIBRARIAN') $r.Body
$adminToken = $admin.token

$r = Call GET '/auth/me' $null $adminToken
Check '/auth/me возвращает пользователя' (($r.Body | ConvertFrom-Json).login -eq 'admin') $r.Body

Write-Output '--- чтение данных ---'
$r = Call GET '/books' $null $adminToken
$books = $r.Body | ConvertFrom-Json
Check 'каталог книг не пуст' ($r.Status -eq 200 -and $books.Count -gt 0) "count=$($books.Count)"

$isbn = $books[0].isbn
$r = Call GET "/books/$isbn" $null $adminToken
Check "карточка книги $isbn" (($r.Body | ConvertFrom-Json).isbn -eq $isbn) $r.Body

$r = Call GET '/books/0000000000000' $null $adminToken
Check 'несуществующая книга -> 404' ($r.Status -eq 404) $r.Body

$r = Call GET '/authors' $null $adminToken
$authors = $r.Body | ConvertFrom-Json
Check 'авторы' ($r.Status -eq 200 -and $authors.Count -gt 0) "count=$($authors.Count)"

$r = Call GET '/halls' $null $adminToken
$halls = $r.Body | ConvertFrom-Json
Check 'залы' ($r.Status -eq 200 -and $halls.Count -gt 0) "count=$($halls.Count)"

$r = Call GET '/copies' $null $adminToken
$copies = $r.Body | ConvertFrom-Json
Check 'экземпляры' ($r.Status -eq 200 -and $copies.Count -gt 0) "count=$($copies.Count)"

$r = Call GET '/stats' $null $adminToken
$stats = $r.Body | ConvertFrom-Json
Check 'статистика' ($r.Status -eq 200 -and $stats.totalBooks -gt 0) $r.Body

$r = Call GET '/loans?scope=recent&limit=3' $null $adminToken
Check 'последние операции' ($r.Status -eq 200 -and ($r.Body | ConvertFrom-Json).Count -le 3) $r.Body

Write-Output '--- обложки ---'
$r = Call GET '/covers/9785389012356' $null $adminToken
Check 'обложка отдаётся как картинка' ($r.Status -eq 200 -and $r.Raw.Headers['Content-Type'] -like 'image/*') "status=$($r.Status)"

Write-Output '--- читатель ---'
$r = Call POST '/auth/login' @{ login = 'ivanov'; password = 'reader123' }
$reader = $r.Body | ConvertFrom-Json
Check 'вход читателя -> 200' ($r.Status -eq 200 -and $reader.user.role -eq 'READER') $r.Body
$readerToken = $reader.token

$r = Call GET '/loans/my' $null $readerToken
Check 'читатель видит свои выдачи' ($r.Status -eq 200) $r.Body

$r = Call GET '/stats' $null $readerToken
Check 'читателю статистика запрещена -> 403' ($r.Status -eq 403) $r.Body

$r = Call POST '/books' @{ isbn = '9785389012356'; title = 'X'; authorId = 1 } $readerToken
Check 'читателю каталог менять нельзя -> 403' ($r.Status -eq 403) $r.Body

Write-Output '--- регистрация ---'
$r = Call GET '/readers/login-available?login=admin' $null
Check 'логин admin занят' ($r.Status -eq 200 -and -not ($r.Body | ConvertFrom-Json).available) $r.Body

$r = Call POST '/readers/register' @{ reader = @{ fullName = 'Тест Тестов'; readerType = 'Студент'; studentTicket = 'T-1'; login = 'smoke_test' }; password = '123' }
Check 'короткий пароль -> 400' ($r.Status -eq 400) $r.Body

Write-Output '--- выдача и возврат ---'
$r = Call POST '/readers' @{ reader = @{ fullName = 'Смоук Тестов'; readerType = 'Студент'; studentTicket = 'SMOKE-1' }; password = $null } $adminToken
Check 'создание читателя' ($r.Status -eq 201) $r.Body
$smokeReader = $r.Body | ConvertFrom-Json

$r = Call POST '/copies' @{ isbn = $isbn; inventoryNumber = 'INV-SMOKE-1' } $adminToken
Check 'создание экземпляра' ($r.Status -eq 201) $r.Body
$smokeCopy = $r.Body | ConvertFrom-Json

$hallId = $halls[0].hallId
$planned = (Get-Date).AddDays(14).ToString('yyyy-MM-dd')
$r = Call POST '/loans' @{ readerId = $smokeReader.readerId; copyId = $smokeCopy.copyId; hallId = $hallId; plannedReturnDate = $planned } $adminToken
Check 'выдача книги -> 201' ($r.Status -eq 201) $r.Body
$loan = $r.Body | ConvertFrom-Json

$r = Call POST '/loans' @{ readerId = $smokeReader.readerId; copyId = $smokeCopy.copyId; hallId = $hallId; plannedReturnDate = $planned } $adminToken
Check 'повторная выдача того же экземпляра -> 400' ($r.Status -eq 400) $r.Body

$r = Call POST '/loans' @{ readerId = $smokeReader.readerId; copyId = $smokeCopy.copyId; hallId = $hallId; plannedReturnDate = 'не дата' } $adminToken
Check 'некорректная дата -> 400' ($r.Status -eq 400) $r.Body

$r = Call POST "/loans/$($loan.loanId)/return" @{ returnDate = (Get-Date).ToString('yyyy-MM-dd'); returnHallId = $hallId; damaged = $false } $adminToken
Check 'возврат книги -> 204' ($r.Status -eq 204) $r.Body

$r = Call GET '/copies' $null $adminToken
$smokeCopyNow = ($r.Body | ConvertFrom-Json) | Where-Object { $_.copyId -eq $smokeCopy.copyId }
Check 'после возврата экземпляр снова доступен' ($smokeCopyNow.status -eq 'Доступен') $smokeCopyNow.status

Write-Output '--- выход ---'
$r = Call POST '/auth/logout' $null $adminToken
Check 'выход -> 204' ($r.Status -eq 204) $r.Body
$r = Call GET '/auth/me' $null $adminToken
Check 'после выхода токен не действует -> 401' ($r.Status -eq 401) $r.Body

Write-Output ''
if ($script:failed -eq 0) { Write-Output 'ВСЕ ПРОВЕРКИ ПРОЙДЕНЫ' } else { Write-Output "ПРОВАЛОВ: $($script:failed)" }

# Уборка временных данных
$mysql = 'C:\Program Files (x86)\MySQL\MySQL Server 5.5\bin\mysql.exe'
if ((Test-Path $mysql) -and $smokeCopy -and $smokeCopy.copyId -and $smokeReader -and $smokeReader.readerId) {
    $sql = "DELETE FROM loans WHERE copy_id = $($smokeCopy.copyId); DELETE FROM book_copies WHERE copy_id = $($smokeCopy.copyId); DELETE FROM readers WHERE reader_id = $($smokeReader.readerId);"
    & $mysql -uroot -p1234 --default-character-set=utf8mb4 dostoevsky_library -e $sql 2>$null
    Write-Output 'временные данные удалены'
}
if ($script:failed -gt 0) { exit 1 }
