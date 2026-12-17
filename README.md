# Elemental Arcana (Forge 1.20.1)

Семь стихий: Огонь, Лёд, Молния, Тьма, Песок, Вода и Природа. У каждой свой храм, фолиант и 6 способностей (Z X C V F B).

## Сборка jar
Нужен JDK 17. `gradlew build` (Windows: `gradlew.bat build`) -> `build/libs/elementalarcana-1.20.1-1.0.0.jar` в папку `mods`.
Без Java: залей проект на GitHub, Actions соберёт jar (вкладка Actions -> Artifacts).

## Храмы (редкость примерно как у деревни; в сундуке — фолиант своей стихии)
| Храм | Где искать | Команда поиска |
|---|---|---|
| Огня (зиккурат) | бесплодные земли, саванны | `/locate structure elementalarcana:fire_temple` |
| Льда (собор) | снежные равнины, тайга, горы | `/locate structure elementalarcana:ice_temple` |
| Молнии (башня) | холмы, горы, луга, равнины | `/locate structure elementalarcana:storm_temple` |
| Тьмы (алтарь-бездна) | тёмный лес, болота, тайга | `/locate structure elementalarcana:dark_temple` |
| Песка (египетский) | пустыни | `/locate structure elementalarcana:sand_temple` |
| Воды (стеклянный купол) | пляжи, берега, реки, болота | `/locate structure elementalarcana:water_temple` |
| Природы (Древо Жизни) | леса, джунгли, вишнёвые рощи | `/locate structure elementalarcana:nature_temple` |

Старые «святилища» отключены (больше не генерируются). Уже созданные в старых чанках остаются; новые храмы — только в новых чанках.

## Игра
ПКМ по фолианту — овладеть стихией. Убийства мобов дают эссенцию. **N** — древо, способности открываются по порядку.
**Z X C V** — заклинания, **F** — передвижение, **B** — ультимейт. Ванильная «смена рук» с F автоматически уходит на R.
Перезарядки: Z 5с, X 10с, C 14с, V 20с, F 13с, B 60с.

## Урон
`config/elementalarcana-common.toml` -> `damageMultiplier` (по умолчанию 0.7).

## Команды (оп)
`/arcana points <n>`, `/arcana element fire|ice|storm|dark|sand|water|nature|none`, `/arcana unlockall`, `/arcana resetcooldowns`, `/arcana reset`
