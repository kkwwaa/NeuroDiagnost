
# 🚀 Запуск проекта

```bash
./gradlew bootRun
```

Приложение поднимается на:

- **http://localhost:8080**

## 🔐 Доступ (Spring Security сейчас отключен в классе `SecurityConfig`)

При первом запуске Spring Boot генерирует временный пароль.

В логах будет строка вида:

```
Using generated security password: <PASSWORD>
```

Использовать для входа:

- **username:** `user`
- **password:** смотри лог запуска


## 📘 Swagger / OpenAPI

Swagger UI доступен по адресу:

- **http://localhost:8080/swagger-ui.html**

OpenAPI спецификация:

- **http://localhost:8080/v3/api-docs**

Если ручек нет — Swagger покажет *“No operations defined in spec”*.

## 🧱 База данных

Используется **PostgreSQL**.

- Имя БД: `neuropsychology`
- Подключение настраивается в `application.yaml`

## 🧩 Liquibase

Liquibase автоматически применяет миграции при запуске.

Главный changelog:

```
src/main/resources/db/changelog/db.changelog-master.yaml
```

Первая миграция со схемой:

```
src/main/resources/db/changelog/changes/001-init-schema.sql
```

При успешном запуске в логах будет:

```
Database is up to date, no changesets to execute
```


## 🧪 Локальные проверки перед push

Перед отправкой изменений необходимо выполнить локальные
проверки, соответствующие основным этапам CI.

### Требования

- JDK 21
- Docker (запущен для интеграционных тестов)
- Git

Все команды выполняются из корневой директории проекта.

### Code Quality

Автоматическое форматирование Kotlin-кода:

```bash
./gradlew ktlintFormat
```

Проверка форматирования и статический анализ:

```bash
./gradlew ktlintCheck detekt
```

Автоматическое исправление 
```bash
   ./gradlew :neuroDiagnost-core:ktlintFormat
```

### Build & Tests

Запуск unit- и integration-тестов:

```bash
./gradlew :neuroDiagnost-core:test
```

Сборка приложения:

```bash
./gradlew :neuroDiagnost-core:bootJar
```

### Полная проверка проекта

Запуск всех Gradle-проверок одной командой:

```bash
./gradlew clean ktlintCheck detekt :neuroDiagnost-core:test :neuroDiagnost-core:bootJar --continue
```

Для Windows (PowerShell):

```powershell
.\gradlew.bat clean ktlintCheck detekt :neuroDiagnost-core:test :neuroDiagnost-core:bootJar --continue
```

### Security

Проверка отсутствия отслеживаемых файлов `.env`:

```bash
git ls-files -- ':(glob)**/.env' ':(glob)**/.env.*' ':(exclude,glob)**/.env.example'
```

Команда не должна выводить файлы.

После создания коммита, но до push, необходимо проверить
историю Git на наличие секретов с помощью Gitleaks.

Для Windows (PowerShell):

```powershell
docker run --rm --network none `
  -e HOME=/tmp `
  -e GIT_CONFIG_COUNT=1 `
  -e GIT_CONFIG_KEY_0=safe.directory `
  -e GIT_CONFIG_VALUE_0=/repo `
  --mount "type=bind,source=$($PWD.Path),target=/repo,readonly" `
  ghcr.io/gitleaks/gitleaks:v8.30.1@sha256:c00b6bd0aeb3071cbcb79009cb16a60dd9e0a7c60e2be9ab65d25e6bc8abbb7f `
  git --redact --log-opts="HEAD" /repo
```

### Отчёты

Отчёты формируются в `neuroDiagnost-core/build/reports/`:

- `ktlint/` — проверка форматирования;
- `detekt/` — статический анализ;
- `tests/test/` — результаты тестирования;
- `jacoco/` — покрытие кода тестами.

При создании или обновлении Pull Request в ветку `master`
проверки автоматически выполняются в GitHub Actions.
