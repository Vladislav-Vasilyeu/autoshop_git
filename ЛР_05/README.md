# Лабораторная работа № 5. Статический анализ и журналирование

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

В основе твоя `laba5`. Checkstyle проверяет импорты, наличие фигурных скобок и имена. Static Analysis выполняется после Build, перед Test. В pom.xml сохраняется исключение RepairOrder.java из ЛР_02.

SLF4J/Logback пишет в консоль и `logs/autoshop.log`. Создание заказа: начало/успех — INFO, недопустимый null — WARN, ошибка сохранения — ERROR. Отказ репозитория воспроизводится тестом shouldLogErrorWhenOrderSavingFails.

В `Проверки/Checkstyle_FAIL.log` сохранён реальный отказ при добавлении временного класса с `import java.util.*`. Временный класс удалён, `Checkstyle_RESTORED.log` подтверждает успешную проверку после исправления.

## Jenkins

Локальное задание: [IPPRPO-LR05](http://localhost:8080/job/IPPRPO-LR05/). Настроенные имена инструментов: JDK21, Maven3.10. Pipeline script from SCM; Script Path `ЛР_05/Jenkinsfile`. Используется общая ветка `codex/labs-01-09` репозитория [autoshop_git](https://github.com/Vladislav-Vasilyeu/autoshop_git/tree/codex/labs-01-09).

## Ответы и результаты

`Ответы_на_вопросы.txt` содержит ответы на все контрольные вопросы именно этой методички. `Проверки` содержит сохранённые результаты выполненных экспериментов; `Проверка_сборки.log` — локальную сборку. Это учебная модель с хранилищем в памяти: после завершения процесса заказы не сохраняются.
