# Лабораторная работа № 2. Автоматизация сборки Apache Maven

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

Сохранён Maven-проект `autoshop_maven`. Координаты: by.ipprpo:autoshop-lab02:1.0-SNAPSHOT. JUnit подключён со scope test. Compiler использует Java release 17; Surefire запускает JUnit 5. Shade формирует запускаемый JAR с правильным Main-Class.

Индивидуальное задание: Checkstyle исключает `**/RepairOrder.java` из обработки. Это пример точечного исключения модели. Остальной код продолжает проверяться; исключение не отключает компиляцию или тестирование этого класса.

Команды: `mvn compile`, `mvn test`, `mvn package`, `mvn verify`. Отчёты тестов: `target/surefire-reports`. Checkstyle привязан к verify; отдельная проверка: `mvn checkstyle:check`.

## Ответы и результаты

`Ответы_на_вопросы.txt` содержит ответы на все контрольные вопросы именно этой методички. `Проверки` содержит сохранённые результаты выполненных экспериментов; `Проверка_сборки.log` — локальную сборку. Это учебная модель с хранилищем в памяти: после завершения процесса заказы не сохраняются.
