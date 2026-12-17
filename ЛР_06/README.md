# Лабораторная работа № 6. Monitoring: Micrometer, Prometheus, Grafana

Вариант 4 — «Автосервис».

## Сборка и запуск

Требуются JDK 17+ (проверено на JDK 21) и Maven. Открыть терминал именно в этой папке.

```powershell
mvn clean verify
```

Результат: `target/application.jar`. Отчёты JUnit: `target/surefire-reports`. Для Windows также есть `build.cmd`.

```powershell
java -jar target/application.jar
```

## Что выполнено

В основе твоя `laba6`. Метрики:

- application_operations_total — учитываемые операции создания заказа;
- application_operations_success_total — успешное создание;
- application_operations_error_total — отказы создания;
- repair_orders_total — созданные заказы.

`java -Dmetrics.port=18081 -jar target/application.jar --serve` запускает демонстрацию и оставляет HTTP endpoint доступным. POST http://127.0.0.1:18081/demo повторяет реальный сценарий и меняет счётчики; GET /metrics возвращает текущие значения. GET /demo не запускает операции.

Настройки Prometheus, источник данных и Dashboard Grafana находятся в monitoring. Панели показывают количество событий и изменения за 5 минут через increase(). Счётчики относятся к текущему процессу и сбрасываются после перезапуска.

## Jenkins

Локальное задание: [IPPRPO-LR06](http://localhost:8080/job/IPPRPO-LR06/). Настроенные имена инструментов: JDK21, Maven3.10. Pipeline script from SCM; Script Path `ЛР_06/Jenkinsfile`. Используется общая ветка `codex/labs-01-09` репозитория [autoshop_git](https://github.com/Vladislav-Vasilyeu/autoshop_git/tree/codex/labs-01-09).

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
