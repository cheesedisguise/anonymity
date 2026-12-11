# Sirius

A Paper plugin that lets `cheesedisguise` become **Sirius**: a completely
separate-looking player with their own name, skin and god-tier elytra-mace kit.

## `/sirius`

Only the players listed in `sirius.allowed-players` (default: `cheesedisguise`)
can use it. Everyone else gets "Unknown or incomplete command", and the command
doesn't show up in their tab-complete.

**Becoming Sirius**

- Everyone else sees the vanilla `cheesedisguise left the game` line.
- Your nametag, chat name and death messages become **Sirius**, and you get the
  Sirius skin. Sirius never gets a join message.
- Sirius is hidden from the tab list, left out of the server-list player count and
  hover sample, and never announces advancements.
- Your own inventory, armour, offhand and XP are saved (in memory and to
  `plugins/Anonymity/stash/<uuid>.yml`), and you're given a fresh, fully stocked kit
  with full health and hunger. Every time you become Sirius, it's a full restock.
- Infinite hidden Strength II and Speed II, plus the enchantment aura and the
  transform cutscene (all toggleable in `config.yml`).

**Turning back**

- The Sirius kit is wiped and your own items come back exactly as they were.
- Everyone else sees `cheesedisguise joined the game`.

**Edge cases**

- Dying as Sirius drops nothing (no free god gear for the killer) and you respawn
  as Sirius with a fresh kit.
- Logging out as Sirius gives your own items back before the server saves, with no
  quit message. You come back as yourself.
- If the server crashes while you're Sirius, your saved inventory is put back the
  next time you join.

## The kit

Armour (netherite, every piece named with a gradient from the skin's colours):

| Piece | Enchantments |
| --- | --- |
| Helmet of Sirius | Protection V, Unbreaking III, Mending, Respiration III, Aqua Affinity |
| Chestplate of Sirius (gold Eye trim) | Protection V, Unbreaking III, Mending |
| Leggings of Sirius | Protection V, Unbreaking III, Mending, Swift Sneak III |
| Boots of Sirius | Protection V, Feather Falling IV, Depth Strider III, Soul Speed III, Unbreaking III, Mending |
| Wings Of Sirius (elytra) | Unbreaking III, Mending |

Hotbar: Blade of Sirius (netherite sword: Sharpness V, Fire Aspect II, Sweeping
Edge III, Looting III, Unbreaking III, Mending), Mace of Sirius (Density V, Wind
Burst III, Fire Aspect II, Unbreaking III, Mending), Breach of Sirius (Breach IV,
Wind Burst III, Fire Aspect II, Unbreaking III, Mending), 64 wind charges, 64
rockets (flight 3), 16 ender pearls, 64 golden apples, a totem, and the elytra.
Offhand: totem.

Inventory: Axe of Sirius (Sharpness V, Efficiency V, Unbreaking III, Mending, for
breaking shields), Shield of Sirius, 128 more rockets, 64 more wind charges, 32 more
pearls, 16 enchanted golden apples, 64 golden carrots, 7 spare totems, 64 cobwebs,
a water bucket, and pots: 2× Strength II, 2× Swiftness II, 2× Instant Health II,
Turtle Master II, Regeneration II (all splash) and a drinkable 8-minute Fire
Resistance.

You spawn wearing the chestplate with the elytra in your hotbar: right-click the
elytra to swap it on for a dive, then right-click the chestplate on the way down
before you smash.

## Building

Requires JDK 21 and Maven.

```bash
mvn package
```

The jar is written to `target/Anonymity-2.0.0.jar`. Built and tested against
Paper **1.21.11**; it needs Paper (not Spigot) for the profile, tab-list and
server-list APIs.

## Changing the skin

`sirius.skin.value` / `sirius.skin.signature` hold a Mojang-signed texture. To use a
different skin, generate a new signed pair (e.g. via <https://mineskin.org>) and
paste it in.
