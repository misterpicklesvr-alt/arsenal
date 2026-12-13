# Arsenal

Custom weapons plugin for Paper 1.21.11.

## Build
Requires a JDK matching `java.version` in pom.xml (25 by default; set to 21 if your server runs Java 21) and Maven.

    mvn clean package

The jar is `target/arsenal-1.0.0.jar`. Drop it in `plugins/`.

## Commands
- `/arsenal list`
- `/arsenal give <weapon|all> [player]` (permission `arsenal.give`, default op)

## Weapons
Stormcaller, Emberfang, Frostbrand, Nightfang, Voidreaper, Graviton Hammer, Phantom Bow.
Each has an on-hit passive and a right-click ability (Phantom Bow: homing arrows, sneak for piercing shot).
Config (`config.yml`): `unbreakable`, `recipes`.
