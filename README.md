# Salty Sea

A NeoForge mod for Minecraft 1.21.1 that turns ocean water into its own fluid, **Salt Water**. You can swim, sail and fish in it, but it isn't "water" for machines, farms, recipes or drinking. To get fresh water out of the sea you have to desalinate it with Create, and that also gives you salt.

Requires **NeoForge 21.1** and **Create 6.0**. Install it on both the server and every client.

> **Before you uninstall:** removing the mod turns every salt water block into air, so your oceans would vanish. Run `/saltysea revert <radius>` over your world first (see [Commands](#commands)).

## What changes

**The sea is salt water.** It looks like the ocean with a slightly greener tint. Boats, Create Aeronautics ships, fishing, swimming, drowning, squid, fish, dolphins, guardians and drowned all work as in water.

**It's useless as water.**
- Create water wheels don't spin in it, boilers won't take it, and fans don't wash with it. No recipe accepts it.
- It doesn't hydrate farmland, grow sugar cane, set concrete or fill cauldrons.
- You can't drink it: glass bottles, canteens and flasks can't be filled from it.

**Where fresh water is:** lakes, rivers and springs above Y 0, rain (cauldrons), ice, and anywhere you carry it to.

**All deep water is salty.** In the overworld, every water block below Y 0 is salt water: cave lakes, aquifers, springs, and any fresh water you pour or pipe down there.

**It's a normal fluid otherwise.** Buckets, Create pumps, pipes, tanks, spouts, item drains and the hose pulley move it, and placed salt water flows like water. Two salt sources don't make a third, so a big intake really drains the sea around it.

**Lava:** where salt water meets lava, the lava turns to obsidian and the salt water boils away. No cobblestone or stone. In the Nether it boils away like water.

**It never freezes.** Frozen oceans keep the ice they generated with, but no new ice forms on salt water.

**Fresh water mixing into the sea turns salty** (when at least 3 of its 6 neighbours are salt water), so breaking kelp in the ocean doesn't leave you fresh water. Bucketing a waterlogged coral fan or shipwreck stair in the sea gives salt water.

## Desalination

| How | What you get |
|---|---|
| **Create mixer over a heated basin** (blaze burner) | 1000 mB salt water → **10 mB fresh water** + 1 salt. About 7 minutes per fresh bucket at 256 RPM. |
| **Same, superheated** | Same 100:1 ratio, faster, and a 25% chance of a second salt. |
| **Evaporation Pan** (5 bricks in a U) | Salt only, no water. Needs sun, or heat underneath (campfire, fire, magma, lava, lit blaze burner). |

Salt water is the only thing that turns into fresh water, and only through the basin. 100 buckets give 1, on purpose: enough to keep a farm or canteen going on an island without a lake, nowhere near enough for steam.

**Salt:** Salty Sea has no salt item of its own. Every salt output is a random item from another mod's salt (`#c:dusts/salt` / `#c:salt`, e.g. Create: Food or Expanded Delight). Without such a mod, desalination still makes fresh water but no salt.

**Salt-cured food:** a raw or cooked meat or fish plus a salt in a crafting grid gives salt-cured food: same nutrition, half the saturation. With [Spoiled](https://modrinth.com/mod/spoiled) it spoils 3× slower; with Tough As Nails it costs 1 thirst to eat.

## Existing worlds

You can add Salty Sea to a world that already exists.
- **Automatically:** each chunk's sea turns salty the first time it loads after the update, a few chunks per tick. Water below Y 0 turns salty everywhere. Ponds, moats and farms above Y 0 that aren't connected to the open sea stay fresh.
- **Up front:** `/saltysea convert <radius>` does every generated chunk in the radius (from the region files, like Chunky) without lag spikes. It resumes after a restart.

What players should know before the update: anything running on sea water (water wheels in the sea, pumps feeding boilers from the sea) stops working once that chunk turns salty, and so does anything using water below Y 0.

## Commands

All need permission level 2 and work in the dimension you run them in (`/execute in <dimension> run saltysea ...` for another).

| Command | What it does |
|---|---|
| `/saltysea convert <radius> [<x> <z>]` | Salt every generated chunk in the radius (default centre: where you are). |
| `/saltysea revert <radius> [<x> <z>]` | Turn all salt water back into fresh water. **Run this before uninstalling.** Reverted chunks aren't salted again. |
| `/saltysea scan <radius> [<x> <z>]` | Count fresh and salt water blocks above and below the deep line. |
| `/saltysea status` / `stop` | Show or stop running jobs. |

## Configuration

`config/saltysea-common.toml` (the server's copy is the one that matters):

| Section | Notable settings |
|---|---|
| `[worldgen]` | `freshZones = ["x,z,radius", ...]` circles that always stay fresh (e.g. a spawn lake); `dimensions`; `floodFillCoast` |
| `[fluid]` | `sourceConversion` (default off), `freshToSaltNeighbours` (3), `lavaMode`, `concreteHardens` |
| `[machines]` | `blockWaterWheels`, `saltyWaterloggedPickup`, `deepSeasCompat` |
| `[pan]` | speed, salt per bucket, heat multiplier, sky and rain rules |
| `[curing]` | saturation and spoil-time multipliers, thirst cost |
| `[deep]` | `deepSaltY` (0), `deepSaltDimensions`, `runtime` |
| `[retrofit]` | `convertOnLoad`, `chunksPerTick`, `minOpenSeaDepth`, `commandMillisPerTick` |

`config/saltysea-client.toml`: `tintColor`, `tintStrength`.

Tags and recipes are datapack-editable: `#saltysea:salty` (ocean biomes), `#saltysea:always_fresh` (rivers, swamps), `#saltysea:salt_outputs`, `#saltysea:curable`, `#saltysea:no_salt_water`, `#c:salt_water`, and the two `saltysea:mixing/evaporate_salt_water*` recipes.

## Compatibility notes

- **Flowing Fluids:** manages salt water like water (finite, evaporates, rain refills). Salt water never refills itself.
- **Origins:** Merlings get all their water powers in salt water; Blazeborn take water damage in it.
- **Tide:** fishing works in salt water and gives ocean fish.
- **Create Deep Seas:** ballast vents and decompression chambers in salt water give salt water, and water drained from ballast tanks is salt water.
- **Shaders (Iris):** salt water is a different block, so some shader packs draw it without their water effects.

## Building

```sh
./gradlew build      # → build/libs/salty-sea-<mc>-<version>.jar
```

Java 21. Compile-only dependencies come from Modrinth Maven.

## License

MIT
