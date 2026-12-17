# Лабораторная работа № 7. Внешние конфигурации и Jenkins Credentials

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

Продолжение ЛР_06. Добавлен отдельный ApplicationConfig, который читает внешний UTF-8 .properties и проверяет обязательные значения. Единственный способ выбора файла — `-Dapp.config=...`; скрытого переключения через APP_CONFIG нет.

| Параметр | dev | test |
|---|---:|---:|
| Рабочие посты | 2 | 3 |
| Стандартный слот, мин | 30 | 60 |
| Максимальная длительность, мин | 240 | 240 |
| Максимум активных записей | 10 | 10 |

Запись занимает рабочий пост до завершения или отмены. Все активные записи в учебной модели относятся к одному текущему окну обслуживания; календарь будущих записей здесь не моделируется. Длительность должна быть положительной, кратной стандартному слоту и не превышать максимум. Два основных параметра — посты и слот — действительно влияют на операции.

Статусы CREATED → IN_PROGRESS → COMPLETED; отмена разрешена из CREATED. Ключ APP_STATUS_KEY требуется для смены статуса в конфигурируемом приложении. Ключ передаётся в сервис через конструктор и проверяется до изменения. Конструктор из старых лабораторных сохранён для совместимости старых тестов; Main использует конфигурируемый конструктор с ключом.

Jenkins Check Configuration использует ENVIRONMENT и Secret text Credential `autoshop-status-key`. Значение передаётся через withCredentials, не сохраняется в исходниках и не печатается.

Ошибки: отсутствующий файл/параметр, текст вместо числа, нулевой пост, недопустимый слот, неизвестное окружение. Запуск завершается с кодом 1 и ERROR. Логи проверок и неизменная SHA256 JAR для dev/test сохранены в Проверки.

## Jenkins

Локальное задание: [IPPRPO-LR07](http://localhost:8080/job/IPPRPO-LR07/). Настроенные имена инструментов: JDK21, Maven3.10. Pipeline script from SCM; Script Path `ЛР_07/Jenkinsfile`. Используется общая ветка `codex/labs-01-09` репозитория [autoshop_git](https://github.com/Vladislav-Vasilyeu/autoshop_git/tree/codex/labs-01-09).

## Стенд мониторинга Windows

Запуск в PowerShell:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/start-monitoring.ps1
```

Скрипт использует установленные в D:\Programs Prometheus и Grafana. Пути можно передать параметрами PrometheusHome и GrafanaHome. Данные и журнал процессов находятся в `%LOCALAPPDATA%\IPPRPO-Monitoring`; путь меняется параметром StateDir. Приложение, Prometheus и отдельная Grafana привязаны к 127.0.0.1, используются порты 18081, 19090 и 13000. Для локального просмотра Dashboard разрешён anonymous Viewer. Одновременно запускать только один такой стенд.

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
