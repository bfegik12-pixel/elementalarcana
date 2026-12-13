# Elemental Arcana: Fire & Ice (Forge 1.20.1)

Магия Огня, Льда, Молнии и Тьмы: святилища с фолиантами, древо способностей (N), по 6 заклинаний на стихию.

## Сборка jar
Нужен JDK 17. В папке проекта:
- Windows: `gradlew.bat build`
- Linux/macOS: `./gradlew build`

Готовый файл: `build/libs/elementalarcana-1.20.1-1.0.0.jar` → в папку `mods` (Forge 47.x, MC 1.20.1; OptiFine совместим).

Без установки Java: залей проект на GitHub — Actions (`.github/workflows/build.yml`) соберёт jar, скачай его из Artifacts.

## Игра
1. Найди святилище (`/locate structure elementalarcana:arcane_shrine`), в сундуке — случайный фолиант Огня, Льда, Молнии или Тьмы; иногда там же лежит Фолиант Забвения (сброс магии). ПКМ — овладеть стихией.
2. Убивай мобов — копится эссенция (чем сильнее моб, тем больше).
3. **N** — древо: способности открываются по порядку (15/40/80/140/220/400).
4. Клавиши: **Z X C V** — заклинания, **F** — передвижение, **B** — ультимейт.
   Ванильная «смена рук» с F автоматически переназначается на R.

## Команды (оп)
`/arcana points <n>`, `/arcana element fire|ice|storm|dark|none`, `/arcana unlockall`, `/arcana resetcooldowns`, `/arcana reset`
