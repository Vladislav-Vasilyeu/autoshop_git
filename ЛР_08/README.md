# Лабораторная работа № 8. Развёртывание, Smoke Testing и Rollback

Вариант 4 — «Автосервис».

## Сборка и запуск

Требуются JDK 17+ (проверено на JDK 21) и Maven. Открыть терминал именно в этой папке.

```powershell
mvn clean verify
```

Результат: `target/application.jar`. Отчёты JUnit: `target/surefire-reports`. Для Windows также есть `build.cmd`.

```powershell
$env:APP_STATUS_KEY = [guid]::NewGuid().ToString('N')
java '-Dapp.config=config/dev.properties' -jar target/application.jar
java '-Dapp.config=config/test.properties' -jar target/application.jar
```

Для обычного запуска достаточно `run.cmd dev` или `run.cmd test` после задания APP_STATUS_KEY. Фиктивный ключ не нужно сохранять в Git.

## Что выполнено

Продолжение ЛР_07. Deploy и Run and Verify добавлены после сборки и тестов. Развёртывание выполняется в `C:\JenkinsDeploy\Autoshop-LR08`, вне исходников и workspace.

`scripts/deploy.ps1` поддерживает Deploy, Verify и Rollback. Сначала проверяются JAR и обе конфигурации, затем сохраняется полный снимок предыдущего JAR и настроек. Ошибка резервирования останавливает обновление. Новый файл сравнивается с результатом Package по SHA256.

Verify запускает Java с выбранным окружением и требует одновременно код 0 и `DEMO_OK environment=...`. При ошибке восстанавливаются JAR и конфигурации. Первый неуспешный деплой удаляет только файлы кандидата, если предыдущей версии нет. Снимки хранятся в backup/<идентификатор>, состояние текущего обновления — transaction.json.

Параметр Jenkins SIMULATE_BAD_CONFIG=true добавляет workstations=0 только в развёрнутую копию. Этап запуска должен упасть, выполнить откат и оставить Jenkins FAILURE. Повторный запуск с false возвращает нормальный режим. На одном задании запрещены параллельные сборки.

Для ручного опыта из PowerShell:

```powershell
$env:APP_STATUS_KEY = [guid]::NewGuid().ToString('N')
.\scripts\deploy.ps1 -Action Deploy -DeployDir C:\JenkinsDeploy\Autoshop-LR08 -Environment dev
.\scripts\deploy.ps1 -Action Verify -DeployDir C:\JenkinsDeploy\Autoshop-LR08 -Environment dev
```

Ключ нужен только Verify. Повторить с test. Для отказа добавить -SimulateBadConfig к Deploy. После возврата ненулевого кода проверить восстановленный JAR и его запуск.

## Jenkins

Локальное задание: [IPPRPO-LR08](http://localhost:8080/job/IPPRPO-LR08/). Настроенные имена инструментов: JDK21, Maven3.10. Pipeline script from SCM; Script Path `ЛР_08/Jenkinsfile`. Используется общая ветка `codex/labs-01-09` репозитория [autoshop_git](https://github.com/Vladislav-Vasilyeu/autoshop_git/tree/codex/labs-01-09).

## Стенд мониторинга Windows

Запуск в PowerShell:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/start-monitoring.ps1
```

Скрипт использует установленные в D:\Programs Prometheus и Grafana. Для Grafana 13 при необходимости устанавливает плагин Prometheus 13.3.2 в отдельный каталог стенда; при первом запуске нужен доступ к сети. Готовность подтверждается проверкой endpoint приложения, Prometheus и источника данных Grafana. Пути можно передать параметрами PrometheusHome и GrafanaHome. Данные и журнал процессов находятся в `%LOCALAPPDATA%\IPPRPO-Monitoring`; путь меняется параметром StateDir. Приложение, Prometheus и отдельная Grafana привязаны к 127.0.0.1, используются порты 18081, 19090 и 13000. Для локального просмотра Dashboard разрешён anonymous Viewer. Одновременно запускать только один такой стенд.

- Метрики: http://127.0.0.1:18081/metrics
- Prometheus: http://127.0.0.1:19090
- Grafana: http://127.0.0.1:13000

Выполнить операцию и дождаться нового scrape:

```powershell
Invoke-WebRequest -Method Post http://127.0.0.1:18081/demo
```

Остановка: `powershell -NoProfile -ExecutionPolicy Bypass -File scripts/stop-monitoring.ps1`. При нестандартном StateDir передать тот же путь. Скрипт проверяет PID и время запуска перед остановкой собственных процессов. Данные сохраняются.

## Ответы и результаты

`Ответы_на_вопросы.txt` содержит ответы на все контрольные вопросы именно этой методички. `Проверки` содержит сохранённые результаты выполненных экспериментов; `Проверка_сборки.log` — локальную сборку. Это учебная модель с хранилищем в памяти: после завершения процесса заказы не сохраняются.
