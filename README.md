# Baby Golems

<a href="https://fatlard1993.github.io/ender-index/mod/github/fatlard1993/baby-golems"><img src="https://fatlard1993.github.io/ender-index/badge.svg" alt="Get it on ender index"></a>

Golems breed. Give two grown ones a block of their metal and they walk together and make a baby, which grows only as you feed it ingots.

![Iron, copper and gold golems in three groups, each a newborn, a half-grown baby and a grown one standing side by side, smallest to largest](screenshots/baby-golems.jpg)

A golem has always been something you build, never something that comes from another golem. This lets the ones you have make more, the way animals do, at a price in metal: a block to each parent, then a baby that stays small until it has eaten its way to full size.

## Which golems

| Golem | Breeds on | Grows on | Ingots to grow |
|---|---|---|---|
| Iron Golem | a block of iron | iron ingots | 24 |
| Copper Golem | a block of copper, any weathering, waxed or not | copper ingots | 9 |
| Gold Golem | a block of gold | gold ingots | 24 |

The gold golem is [Gold Golem](https://github.com/fatlard1993/gold-golem)'s, and breeds wherever that mod is installed too. Without it, nothing about this mod changes.

A pair has to be of one kind: an iron golem and a gold golem in love side by side make nothing.

## Breeding

**Use a block of the golem's metal on a grown one** and it falls in love, as an animal fed its food does: hearts over its head, for thirty seconds. Two of a kind in love within eight blocks of each other walk together and make a baby. Copper golems make twins or triplets, and now and then (one time in twenty) quadruplets. Then neither breeds again for five minutes, and the pair drops a little experience, as animals do.

The block is used up, unless you are in creative. A golem already in love, on its cooldown, or still a baby takes no block.

**Use a golem's spawn egg on a golem of its kind** and a newborn hatches beside it, the way an egg used on an animal hatches a baby animal. A name given to the egg goes to the baby. Without this mod an egg used that way does nothing to a golem, because the game only hatches babies of mobs that already have them.

A bred or hatched iron or gold golem counts as player made, the same as one you built: it never turns on a player, and a village does not count it among the golems it raised.

## Growing up

**A baby does not grow by itself.** It is born at half a grown one's size, with half its health and half its strength, and stays that way until it is fed.

**Use an ingot of its metal on it** and it grows a step: a little bigger, a little stronger, and a quarter of its health mended, which is what an iron ingot does for an iron golem. The step is the same size for every ingot, so a baby iron golem twelve ingots in is exactly halfway between a newborn and a grown one. The last ingot makes it a grown golem, at its kind's full size, with its kind's full health.

An iron ingot given to a baby iron golem grows it instead of only mending it, and the same goes for gold. Given to a grown one, an ingot mends it as it always has.

**A baby with no room to grow refuses the ingot.** Under a ceiling or against a wall it would grow into the blocks and suffocate, so it keeps its size and you keep the ingot, and it says so.

## A baby does not fight

A baby golem is passive. It takes no target of any kind: a baby iron golem does not hunt monsters, defend its village or hit back when struck, and a baby gold golem fights nothing either. It keeps away from monsters that come within ten blocks, and runs when it is hurt, the way a baby animal does.

Zombies still go after iron golems, babies included, which is what the running is for.

Growing up gives it its kind's nature back.

## A baby gold golem has no gilt

A gold golem mends the hurt around it by spending its gilt. A baby has none: it mends nobody, earns none back, and refuses gold nuggets and golden carrots, since it has nothing to top up. Once grown it starts holding gilt like any other, beginning from empty, so feed it if you want it mending straight away.

## A baby copper golem does not work

With [Copper Golem Workers](https://github.com/fatlard1993/copper-golem-workers) installed, a baby copper golem cannot be claimed or programmed: sneaking and using it with an empty hand only tells you it is too young to work. Once grown it is claimed and programmed like any other.

## A baby copper golem never becomes a statue

It still oxidizes, but it never sets into a statue the way a fully oxidized copper golem can. A statue keeps only a golem's name, so the one that came back out of it under an axe would be a grown golem, and every ingot fed to the baby would be lost.

## Looking at one

With [block-tip](https://github.com/fatlard1993/block-tip) installed, the card calls it a baby (**Baby Iron Golem**, **Baby Copper Golem**, **Baby Gold Golem**), draws how far it has grown as a green bar over its health, the green the card uses for a growing crop, and says how many ingots that is: **Fed 12/24 Iron Ingots**. A golem somebody has named keeps its name.

![Looking at a half-grown baby iron golem with an iron ingot in hand: the card reads Baby Iron Golem, Fed 12/24 Iron Ingots, with a green bar half full over its health, between a newborn and a grown one](screenshots/baby-golem-card.jpg)

Without it, feeding a baby says how far along it is above your hotbar.

## Baby shaped

A baby is not a grown golem shrunk. Like a baby animal it has a big head on a short, narrow body, with stubby arms and legs, and fills out into its kind's own shape as it grows: slowly at first, so one halfway to its size still looks like a baby, then faster over the last ingots. It is the golem's own model with its parts resized, so it keeps its texture, its cracks, its flower and every way it moves.

## For server owners

Server-side, with [Fabric API](https://modrinth.com/mod/fabric-api) and [Pandorical](https://github.com/fatlard1993/pandorical) beside it. Players need nothing installed: a baby's size travels as one of the game's own attributes, which every client already knows how to draw. A player with Pandorical sees more, a baby's shape as well as its size.

### None of them is a new mob

A baby is the game's own golem, smaller. Its size, health and strength are written into its own attributes and saved with it, and its size is sent to every client, so a vanilla client sees a baby at its true size with its hitbox to match.

**Removing this mod leaves its babies small.** The attributes are saved on the golem, so they stay; the babies just stop growing, and stop being careful.

### Pandorical

Pandorical is required on the server; the mod will not load without it. It introduces the mod to players who join, and tells returning players what changed.

A baby's shape is drawn by Pandorical, so a player needs Pandorical installed to see it. Without it a player sees the baby at its true size, in a grown golem's shape.

### Development

Building, the icon and the tests are in [DEVELOPMENT.md](DEVELOPMENT.md).

### License

MIT, see [LICENSE](LICENSE).
