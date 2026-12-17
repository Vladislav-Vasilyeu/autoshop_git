# Лабораторная работа № 4. Интеграция Git и Jenkins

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

В основе твой `autoshop_git`. Сохранён дополнительный сценарий cancelRepair: отменяется только CREATED-заказ, отменённый заказ нельзя начать. Оба поведения проверяются JUnit.

Jenkins использует Pipeline script from SCM и `checkout scm`. Poll SCM: `H/5 * * * *`. Проверяется именно изменение Git, а не безусловный запуск по таймеру. Jenkinsfile хранится вместе с исходниками.

В общем репозитории указываются ветка codex/labs-01-09 и Script Path `ЛР_04/Jenkinsfile`. В собственном отдельном репозитории этой папки Script Path — `Jenkinsfile`.

## Jenkins

Локальное задание: [IPPRPO-LR04](http://localhost:8080/job/IPPRPO-LR04/). Настроенные имена инструментов: JDK21, Maven3.10. Pipeline script from SCM; Script Path `ЛР_04/Jenkinsfile`. Используется общая ветка `codex/labs-01-09` репозитория [autoshop_git](https://github.com/Vladislav-Vasilyeu/autoshop_git/tree/codex/labs-01-09).

## Ответы и результаты

`Ответы_на_вопросы.txt` содержит ответы на все контрольные вопросы именно этой методички. `Проверки` содержит сохранённые результаты выполненных экспериментов; `Проверка_сборки.log` — локальную сборку. Это учебная модель с хранилищем в памяти: после завершения процесса заказы не сохраняются.
