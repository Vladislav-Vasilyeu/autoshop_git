# Лабораторная работа № 3. Базовый Jenkins Pipeline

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

В основе твой проект `autoshop_Jenkins`. Pipeline выполняет Checkout, Build, Test, Package, Inspect Target. Индивидуальное задание — вывести содержимое target и проверить наличие application.jar.

В исходном тесте shouldCreateAndStartRepair после startRepair ожидался COMPLETED. Для рабочей версии восстановлен правильный IN_PROGRESS. Это позволяет отдельно показать успешный конвейер и намеренное падение теста.

Воспроизводимый опыт: в отдельной тестовой ветке заменить первое ожидание IN_PROGRESS на COMPLETED, сделать commit/push и запустить задание. Test должен упасть, Package пропуститься. После опыта вернуть ожидание и повторить запуск. Проверенный автоматический эксперимент с ошибкой теста также есть в ЛР_09.

## Jenkins

Локальное задание: [IPPRPO-LR03](http://localhost:8080/job/IPPRPO-LR03/). Настроенные имена инструментов: JDK21, Maven3.10. Pipeline script from SCM; Script Path `ЛР_03/Jenkinsfile`. Используется общая ветка `codex/labs-01-09` репозитория [autoshop_git](https://github.com/Vladislav-Vasilyeu/autoshop_git/tree/codex/labs-01-09).

## Ответы и результаты

`Ответы_на_вопросы.txt` содержит ответы на все контрольные вопросы именно этой методички. `Проверки` содержит сохранённые результаты выполненных экспериментов; `Проверка_сборки.log` — локальную сборку. Это учебная модель с хранилищем в памяти: после завершения процесса заказы не сохраняются.
