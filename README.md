# ИППРПО. Выполненные лабораторные работы

Вариант 4 — «Автосервис». Полный комплект из девяти самостоятельных папок. № 1–6 основаны на ранее выполненных проектах из «Готовые лабораторные». № 7–9 продолжают шестую работу. Исходные папки сохранены.

| Папка | Тема |
|---|---|
| [ЛР_01](ЛР_01/README.md) | Слабая связанность и Dependency Injection |
| [ЛР_02](ЛР_02/README.md) | Автоматизация сборки Apache Maven |
| [ЛР_03](ЛР_03/README.md) | Базовый Jenkins Pipeline |
| [ЛР_04](ЛР_04/README.md) | Интеграция Git и Jenkins |
| [ЛР_05](ЛР_05/README.md) | Статический анализ и журналирование |
| [ЛР_06](ЛР_06/README.md) | Monitoring: Micrometer, Prometheus, Grafana |
| [ЛР_07](ЛР_07/README.md) | Внешние конфигурации и Jenkins Credentials |
| [ЛР_08](ЛР_08/README.md) | Развёртывание, Smoke Testing и Rollback |
| [ЛР_09](ЛР_09/README.md) | Надёжность и обработка сбоев |

В каждой папке: исходники, pom.xml, JUnit-тесты, команды сборки/запуска, README и `Ответы_на_вопросы.txt`. Всего 193 ответа на контрольные вопросы, включая три части ЛР_01. Для № 3–9 — отдельные Jenkinsfile; для № 6–9 — конфигурация мониторинга; для № 7–9 — внешние dev/test.properties; для № 8–9 — скрипт развёртывания и отката.

Начать с README нужной лабораторной. Общая команда проверки — `mvn clean verify` внутри её папки. Готовый исполняемый JAR находится в target/application.jar. В Git результаты target не отправляются; после клонирования выполнить сборку.

[Результаты выполненных проверок и экспериментов](ПРОВЕРКА.md).

## Публикация и Jenkins

Ветка [codex/labs-01-09](https://github.com/Vladislav-Vasilyeu/autoshop_git/tree/codex/labs-01-09) в существующем репозитории. Каждая лабораторная размещена в собственной папке. Текущая основная ветка репозитория не заменяется.

Jenkins: задания IPPRPO-LR03 — IPPRPO-LR09 на http://localhost:8080. Старые задания Lab3-Autoservice и Lab4_Git сохранены. Для ЛР_01–02 Jenkins методичкой ещё не требуется.

Учебный Secret text `autoshop-status-key` хранится в Jenkins Credentials и используется только на этапе запуска конфигурируемого приложения. Локально APP_STATUS_KEY можно задать случайным фиктивным значением. Пароль администратора Jenkins в комплект не входит.

## Использованные технические справочники

- [Jenkins Pipeline syntax](https://www.jenkins.io/doc/book/pipeline/syntax/)
- [Jenkinsfile and credentials](https://www.jenkins.io/doc/book/pipeline/jenkinsfile/)
- [Micrometer Prometheus](https://docs.micrometer.io/micrometer/reference/implementations/prometheus)
- [Maven Shade Plugin](https://maven.apache.org/plugins/maven-shade-plugin/usage.html)

Точные задания и контрольные вопросы взяты из локальных методичек `Лабораторные работы/ЛР_N_ИППРПО.docx`.
