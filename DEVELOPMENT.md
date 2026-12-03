# Development

## Building

```
./gradlew build
```

or, from anywhere in the suite, `mc-build baby-golems`.

Compiles against Pandorical's working tree as a subproject, and against
block-tip's built jar as an optional compile-only dependency. If block-tip is
checked out but not built, the build stops and says so rather than quietly
dropping the integration.

gold-golem is never compiled against. Its golem is found by entity type id
(`Kind.GOLD`), and the two mixins into its classes (`GoldGolemMixin`,
`GoldGolemTipsMixin`) name their targets as strings and are offered by the
config plugin `GoldGolemMixins` only when it is loaded, so a server without it
neither breaks nor logs a missing target.

## Installing

Server-side. Drop the jar in the server's `mods/` alongside Pandorical. Players
need nothing.

## How it fits together

| class | what it holds |
|---|---|
| `Kind` | which golems breed: type id, the block, the ingot, ingots to grow, what a baby refuses |
| `Love` | who is in love (in memory, thirty seconds), pairing, walking together, the birth, the cooldown (`READY_AT`, saved) |
| `Babies` | who is a baby (`FED`, saved: ingots so far), the size for that, growing up, the room check |
| `Gentle` | a baby's two goals, fleeing when hurt and keeping from monsters, added and taken away |
| `Feeding` | the right click: block to love, ingot to growth, egg to a hatchling, refusals |
| `Shapes` | the baby shape: a Pandorical model of part transforms for every ingot fed, made and registered as the server starts |

A baby is a golem with the `FED` attachment. Its size is one modifier, id
`baby_size`, `ADD_MULTIPLIED_BASE`, on scale, max health and attack damage
alike, so a gold golem (scale 0.7 by its base) is a 0.35 newborn and a 0.7
grown one. The modifier is said again on every load.

Walking together asks both ways a golem can be told to move: its navigation,
which the iron golem's goals follow, and its brain's `WALK_TARGET`, which the
copper golem's does. A brain without that memory ignores it.

The spawn egg is answered in `Feeding` before the game's own egg path, which
creates the offspring, asks `setBaby(true)`, and gives up when `isBaby()` is
still false, as it always is for a golem.

A baby's shape is Pandorical part transforms over the golem's own model:
each top-level part resized, and moved so the soles stay on the ground and
each part still meets the one below it. `Shapes.solve` works the offsets out
from where the game builds each part (`Shapes.IRON`, `Shapes.COPPER`, and for
the gold golem, read from gold-golem's own body model, which its babies' models
copy and add transforms to). The copper golem's head and arms hang off its
body, so only its legs shorten. One model per ingot fed, `baby_<golem>_<fed>`,
built in memory and registered as assets on `SERVER_STARTING`, after every mod
has started, because gold-golem's body is read from what it registered. A baby
shape stands shorter than a grown one at the same scale, so each is drawn
larger by exactly that, which puts its head at the top of its hitbox.

A baby takes no target because `MobMixin` refuses `Mob.setTarget` for one:
every way a golem picks a fight ends in that call.

A baby gold golem's gilt is emptied at the top of its `aiStep`, ahead of the
pulse that would spend it, and its block-tip meter answers nothing, which
leaves the card's one bar for growth.

## The icon

```
python3 generate_icon.py
```

Cuts the iron golem's face, nose included, out of the vanilla texture in the
Loom cache, and lays a grown one and a baby exactly half its size under a
heart. Idempotent; it needs only a build having happened once so the jar is
cached.

## Tests

```
xvfb-run -a -s "-screen 0 2048x1152x24" ./gradlew runClientGameTest -Ptest.level=full
```

Client gametests, so they open a window; run them under xvfb. Without
`-Ptest.level=full` only the smoke run happens: a world is joined once and no
test body runs, which still prints every test as PASSED. Each body prints its
own lines (how long each pair took to breed, each card read), so a full run can
be told from a smoke one.

block-tip and gold-golem are put on the tests' runtime from their built jars
by `build.gradle`. The tests fail, rather than skip, when gold-golem is
missing.

- **SmokeTest** - the mod loads, its mixins bind, and a world comes up.
- **GolemsBreed** - for the iron, copper and gold golem, a pair six blocks
  apart with their AI on, each given a block (a weathered waxed one for
  copper), walks together and makes one baby: a newborn at half scale and half
  health, at full health, player made. The block is used up; a golem in love,
  a parent on its cooldown and a baby take no block. An iron golem and a gold
  golem in love side by side make nothing.
- **BabiesGrow** - for each kind: another metal's ingot is refused and kept;
  each ingot of its own grows it a step, by exactly the expected scale, and
  mends a quarter of its health; it is still a baby one ingot short; the last
  makes it grown at its kind's full scale, health and strength, and a grown one
  takes an ingot as a mend, not growth. A baby iron golem eleven ingots in,
  under a two-block ceiling, refuses the twelfth and keeps it, and takes it
  once the ceiling is gone. The card's name, words and bar are read through
  block-tip at the start and one ingot from the end.
- **BabiesAreGentle** - beside an unhurtable zombie that stands still, a grown
  iron golem targets it and a baby, struck by it, does not, and backs away
  (it prints the furthest it got). A baby gold golem has no gilt, takes no target, does
  not mend the hurt villager beside it where a grown one mends its own, and
  refuses a gold nugget.

- **EggsHatchBabies** - for each kind, its spawn egg used on a grown one
  hatches one newborn beside it at half scale and full health, takes the
  egg's name, is player made, and uses the egg up; another kind's egg there
  hatches nothing.

- **BabiesLookLikeBabies** - for each kind, the client is told to draw a
  newborn with its newborn model, one fed once with the next, and a grown one
  with nothing; the first and last models are on the client to read.

- **GolemsPictured** - the README's two pictures, taken only with
  `-Ppictures`, which also copies them into `screenshots/`: every kind
  newborn, half grown and grown (`baby-golems`), and the block-tip card on a
  half-grown baby iron golem with an ingot in hand (`baby-golem-card`).

```
xvfb-run -a -s "-screen 0 2048x1152x24" ./gradlew runClientGameTest -Ptest.level=full -Ppictures
```

## What to check by hand

- **How a baby looks.** The scale and which model is drawn are tested;
  whether the shape looks right, how a growing one reads ingot by ingot, and
  how a baby walks in it, are a matter of looking.
- **Breeding in the open.** The tests breed in walled yards. A copper golem
  busy with its chests, or an iron golem patrolling a village, has its own
  business, and a pair that never reaches each other in thirty seconds falls
  out of love as animals do.
- **The overlay messages.** Shown with English fallbacks; nothing reads them
  in the tests.
