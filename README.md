# Salty Sea

A NeoForge mod for Minecraft 1.21.1 that turns ocean water into its own fluid, **Salt Water**. You can swim, sail and fish in it, but it isn't "water" for machines, farms, recipes or drinking. To get fresh water out of the sea you have to desalinate it with Create, and that also gives you salt.

Requires **NeoForge 21.1** and **Create 6.0**. Install it on both the server and every client.

> **Before you uninstall:** removing the mod turns every salt water block into air, so your oceans would vanish. Run `/saltysea revert <radius>` over your world first (see [Commands](#commands)).

## What changes

**The sea is salt water.** It looks like the ocean with a slightly greener tint. Where it meets fresh water (a river mouth), the two colours fade into each other over a few blocks, like biome blending. Boats, Create Aeronautics ships, fishing (vanilla and Tide), swimming, drowning, squid, fish, dolphins, guardians, drowned, conduits, bubbles and bubble columns all work as in water.

**Ocean mobs from other mods live in it too.** Their own spawn rules and AI often check for water themselves, so Salty Sea also counts salt water as water for: Hybrid Aquatic (fish, squid, crabs, minibosses, and its sea plants, clams, vents and buoys), Alex's Mobs (orcas, whales, sharks, lobsters...), Alex's Caves (the Abyssal Chasm is below Y 0, so all salt water), Critters and Companions, and Tide.

**Swimming in it stings** (configurable, `[swimming]`): you run out of air twice as fast with your head in salt water, and the salt burns your eyes (blindness while submerged) unless you wear a diving helmet, pressure goggles or a turtle shell. Optional damage every second is off by default. Merlings (Origins) are immune unless `merlingsAffected` is on.

**It's useless as water.**
- Create water wheels don't spin in it, boilers won't take it, and fans don't wash with it. No recipe accepts it.
- It doesn't hydrate farmland, grow sugar cane, set concrete or fill cauldrons.
- You can't drink it: glass bottles, canteens and flasks can't be filled from it.

**Where fresh water is:** lakes, rivers and springs above Y 0, rain (cauldrons), ice, and anywhere you carry it to.

**All deep water is salty.** In the overworld, every water block below Y 0 is salt water: cave lakes, aquifers, springs, and any fresh water you pour or pipe down there.

**It's a normal fluid otherwise.** Buckets, Create pumps, pipes, tanks, spouts, item drains and the hose pulley move it, and placed salt water flows like water. Two salt sources don't make a third, so a big intake really drains the sea around it.

**Lava:** where salt water meets lava, the lava turns to obsidian and the salt water boils away. No cobblestone or stone. In the Nether it boils away like water.

**It never freezes.** Frozen oceans keep the ice they generated with, but no new ice forms on salt water.

**Salt water waterlogs blocks like water does.** Everything that can hold water (stairs, slabs, fences, coral, sea pickles, kelp, seagrass, bubble columns, and any modded waterloggable block) can hold salt water instead. Kelp, seagrass and coral in the sea hold salt water. A salt water bucket waterlogs a slab with salt water, bucketing it gives salt water back, and breaking it leaves salt water. Coral lives in salt water. Under the hood, each such block gets one more block state property, `salty`.

**Kelp doesn't grow in salt water.** You can place it there block by block (vanilla kelp and Hybrid Aquatic's bull kelp, delesseria and sargassum), and kelp that generated in the sea stays, but it only grows, by itself or with bone meal, in fresh water. Set `[plants] kelpGrows` to `true` to let it grow in the sea.

**Fresh water mixing into the sea turns salty** (when at least 3 of its 6 neighbours are salt water).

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
- **Automatically:** each chunk's sea turns salty the moment it is read from disk, before any player sees it. That happens on the chunk loading threads (off the main server thread with C2ME) and sends nothing extra to players, so it doesn't cost TPS. Water below Y 0 turns salty everywhere. Ponds, moats and farms above Y 0 that aren't connected to the open sea stay fresh.
  - **Untouched chunks** (players have spent less than a minute near them, `untouchedTicks`) can't hold builds, so they're salted exactly as if they had been generated with Salty Sea: the same result as deleting and regenerating them, without the cost of regenerating.
  - **Visited chunks** get a careful rule (only open sea at least `minOpenSeaDepth` deep starts the salt), then the salty sea next to them spreads into their shallow coast. That part runs on the main thread, within `millisPerTick` (3 ms) per tick.
  - **New chunks** come out of worldgen salty and are never converted again.
- **Up front:** `/saltysea convert <radius>` loads every generated chunk in the radius (from the region files, like Chunky), which salts it as above. It resumes after a restart.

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
| `[plants]` | `kelpGrows` (off): kelp grows in salt water |
| `[machines]` | `blockWaterWheels`, `saltyWaterloggedPickup`, `deepSeasCompat` |
| `[swimming]` | `airLossMultiplier` (2.0), `damagePerSecond` (0 = off), `blindness` (on), `merlingsAffected` (off), `merlingOrigins` |
| `[merlings]` | `noThirst` (on): with Tough As Nails, Merlings have no thirst bar and never need to drink |
| `[pan]` | speed, salt per bucket, heat multiplier, sky and rain rules |
| `[curing]` | saturation and spoil-time multipliers, thirst cost |
| `[deep]` | `deepSaltY` (0), `deepSaltDimensions`, `runtime` |
| `[retrofit]` | `convertOnLoad`, `untouchedTicks`, `millisPerTick`, `minOpenSeaDepth`, `commandMillisPerTick` |

`config/saltysea-client.toml`: `tintColor`, `tintStrength`, `blendRadius` (0 = hard edge, 2 = 5x5 blend).

Tags and recipes are datapack-editable: `#saltysea:salty` (ocean biomes), `#saltysea:always_fresh` (rivers, swamps), `#saltysea:salt_outputs`, `#saltysea:curable`, `#saltysea:no_salt_water`, `#saltysea:protects_eyes` (helmets that stop the salt blindness), `#c:salt_water`, and the two `saltysea:mixing/evaporate_salt_water*` recipes.

## Compatibility notes

- **Flowing Fluids:** manages salt water like water (finite, evaporates, rain refills). Salt water never refills itself.
- **Origins:** Merlings get all their water powers in salt water; Blazeborn take water damage in it.
- **Tough As Nails:** with `[merlings] noThirst` on (the default), Merlings have no thirst: the thirst bar is hidden, they never get thirsty, and eating salt-cured food doesn't cost them thirst. Their hunger works as normal. Install the mod on the server and every client, since the bar is hidden on the client. Anyone who stops being a Merling (for example by re-rolling their origin) starts again with a full thirst bar.
- **Tide:** fishing works in salt water. What bites follows the water your bobber is in: salt water gives Tide's saltwater fish and fresh water its freshwater fish, whatever the biome (so a trench gives sea fish and an island pond lake fish). Tide fish spawn in salt water.
- **Sodium:** salt water gets Sodium's smooth per-vertex water colours, blended with fresh water where they meet.
- **BlueMap:** salt water, and blocks and plants holding it, look like normal water on the map. Maps rendered with an older version need a re-render (`/bluemap force-update <map>`).
- **Create Deep Seas:** ballast vents and decompression chambers in salt water give salt water, and water drained from ballast tanks is salt water.
- **Shaders (Iris):** salt water is a different block, so some shader packs draw it without their water effects.

## Building

```sh
./gradlew build      # → build/libs/salty-sea-<mc>-<version>.jar
```

Java 21. Compile-only dependencies come from Modrinth Maven.

## License

MIT
