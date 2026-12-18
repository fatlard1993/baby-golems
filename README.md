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

## Good to know

- **Use a block of the golem's metal on a grown one** and it falls in love. Two of a kind in love within eight blocks of each other walk together and make a baby.
- **A baby does not grow by itself.** Use an ingot of its metal on it and it grows a step. The last ingot makes it a grown golem.
- **A baby with no room to grow refuses the ingot.**
- **A baby golem is passive.** It keeps away from monsters, and runs when it is hurt. Growing up gives it its kind's nature back.

## Learn more

- [Breeding](docs/breeding.md): pairs, love and twins, what a block costs, hatching from a spawn egg, and how a bred golem counts.
- [Growing up](docs/growing-up.md): what each ingot does, room to grow, how a baby looks on a block-tip card, and its baby shape.
- [What a baby will not do](docs/babies.md): fight, mend with gilt, work, or become a statue.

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
