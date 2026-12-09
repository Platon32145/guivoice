# VoiceHud

Индикатор говорящих для Simple Voice Chat **без клиентских модов**: вверху по центру экрана
одна строка из серых плашек с микрофоном и ником (по плашке на каждого говорящего). Показывается только тем,
кто рядом, самому говорящему не показывается, ширина плашки подстраивается под длину ника.

> **Статус: код написан, но НЕ собирался и НЕ запускался.** При написании не было доступа к
> Paper API и Simple Voice Chat API, поэтому проверялась только внутренняя согласованность кода.
> Первая сборка и тест на сервере могут потребовать мелких правок. См. раздел «Что не проверено».

## Как это работает
1. Плагин подписывается на серверное событие SVC `MicrophonePacketEvent` и знает, кто говорит.
2. Каждому зрителю (рядом / в одной группе, кроме самого говорящего) показывается boss bar цвета WHITE.
3. Ресурпак делает белый boss bar невидимым и даёт шрифт `voicehud:ui`: серая плашка, значок микрофона и
   сдвиги. Строка собирается так: сдвиг, плашка нужной ширины, возврат назад, микрофон, ник.
   Ширина ника считается по таблице ширин символов стандартного шрифта (для ников точная).

## Сборка
```
gradle build
```
Перед этим проверьте `gradle.properties`: `paperApiVersion`, `voicechatApiVersion`, `javaVersion`.
Готовый jar: `build/libs/VoiceHud-1.0.0.jar` → в `plugins/`.

## Ресурпак
Папка `resourcepack/voicehud` — для ItemsAdder: положите её в `plugins/ItemsAdder/contents/`
(внутри `configs/voicehud.yml` и `assets/...`), затем `/iazip` и перезагрузка пака у игроков.
Если ваша версия ItemsAdder ожидает другую раскладку сырых ассетов, смотрите их вики про добавление
собственных ассетов; главное, чтобы в итоговый пак попали файлы:
- `assets/voicehud/font/ui.json`
- `assets/voicehud/textures/font/plate.png` и `mic.png`
- `assets/minecraft/textures/gui/sprites/boss_bar/white_background.png`
- `assets/minecraft/textures/gui/sprites/boss_bar/white_progress.png`

Проверьте, что ItemsAdder не подменяет эти же файлы сам.
Папка `resourcepack-standalone` — отдельный пак для проверки вне ItemsAdder
(в `pack.mcmeta` поставьте правильный `pack_format` под вашу версию клиента).

Белые boss bar от других плагинов тоже станут невидимыми. Босс-бары ванили (дракон розовый, визер
фиолетовый, рейд красный) не затрагиваются.

## Настройка
`plugins/VoiceHud/config.yml`. Главное:
- `max-speakers`, `max-width`, `gap` — сколько плашек помещается в строку, максимальная ширина строки и
  расстояние между плашками. Строка центрируется самим boss bar, поэтому от масштаба интерфейса положение
  не зависит.
- `name-source` — `nick` (ник игрока, по умолчанию) или `character` (имя персонажа CharacterSwitcher).
- `hear-distance`, `whisper-distance` — должны совпадать с `voicechat-server.properties`.
- `mic-color`, `name-color`, `hold-ms`.

Команды: `/voicehud toggle` (игрок), `/voicehud reload` (`voicehud.admin`).
Права: `voicehud.use` (по умолчанию да), `voicehud.admin`, `voicehud.hide` (скрыть HUD игроку).

## Что не проверено (проверить в первую очередь)
1. Версии Paper API и `voicechat-api` в `gradle.properties` (стоят по догадке).
2. Что таблица ширин символов (`TextWidth`) совпадает со шрифтом вашей версии клиента: если плашка
   выходит короче или длиннее ника, поправьте значения там.
3. Что клиент рисует плашку позади текста (порядок отрисовки глифов) и что у плашки нет заметной тени.
4. Дистанции слышимости берутся из `config.yml`, а не из SVC: при смене настроек SVC обновите `hear-distance` и `whisper-distance` вручную.
5. Точные имена и размеры спрайтов boss bar в клиенте вашей версии.
6. Раскладку сырых ассетов в ItemsAdder и отсутствие конфликтов с его собственным паком.
7. Названия API SVC: `VoicechatConnection.isDisabled()`, `getGroup()`, `MicrophonePacket.isWhispering()`,
   `VoicechatServerApi.getConnectionOf(UUID)`.

## Сборка через GitHub Actions
Залейте содержимое папки `voicehud` в репозиторий GitHub (вместе с `.github/workflows/build.yml`).
Вкладка Actions → последний запуск → Artifacts → `VoiceHud-jar`. Если сборка упала, откройте лог:
чаще всего причина в версиях `paperApiVersion` / `voicechatApiVersion` в `gradle.properties`.
