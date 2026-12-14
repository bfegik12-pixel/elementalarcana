# Elemental Arcana (Forge 1.20.1)

Магия Огня, Льда, Молнии, Тьмы и Песка: пять уникальных храмов, фолианты стихий, древо способностей (N),
по шесть заклинаний на стихию (Z X C V F B).

## Сборка jar
Нужен JDK 17. `gradlew build` (Windows: `gradlew.bat build`) -> `build/libs/elementalarcana-1.20.1-1.0.0.jar` в папку `mods`.
Без Java: залей проект на GitHub, Actions соберёт jar (вкладка Actions -> Artifacts).

## Храмы (в каждом сундуке — фолиант своей стихии)
| Храм | Где искать | Команда поиска |
|---|---|---|
| Храм Огня (зиккурат) | бесплодные земли, саванны | `/locate structure elementalarcana:fire_temple` |
| Храм Льда (собор) | снежные равнины, тайга, горы, ледяные шипы | `/locate structure elementalarcana:ice_temple` |
| Храм Молнии (башня) | холмы, горы, луга, равнины | `/locate structure elementalarcana:storm_temple` |
| Храм Тьмы (алтарь-бездна) | тёмный лес, болота, тайга | `/locate structure elementalarcana:dark_temple` |
| Храм Песка (египетский) | пустыни, пляжи | `/locate structure elementalarcana:sand_temple` |

В сундуках иногда лежит Фолиант Забвения (сброс магии). Новые храмы появляются только в НОВЫХ чанках.

## Игра
ПКМ по фолианту — овладеть стихией. Убийства мобов дают эссенцию. **N** — древо, способности открываются по порядку.
**Z X C V** — заклинания, **F** — передвижение, **B** — ультимейт. Ванильная «смена рук» с F автоматически уходит на R.

## Урон
Множитель урона всех способностей: `config/elementalarcana-common.toml` -> `damageMultiplier` (по умолчанию 0.7).

## Команды (оп)
`/arcana points <n>`, `/arcana element fire|ice|storm|dark|sand|none`, `/arcana unlockall`, `/arcana resetcooldowns`, `/arcana reset`
