# Changelog

## 2.2.0

- **Equipment tab in the roster (U).** Shows what a sellsword wears and holds next to your own inventory: click an item
  to hand it over, click a worn piece to take it back. The sellsword has to be standing within 16 blocks. Crouch and use
  still works, and gear your sellswords already carry stays where it is.
- **New sellsword animations.** Walking, running and standing still are smoother, sellswords take up a fighting stance
  when they have an enemy, and attacks are three different cuts with a follow-through; Menders and Arcanists cast, and
  the Bulwark's Challenge is a shield bash. Worn armour moves along.
- **Fixed:** on 1.20.1, 1.21.1 and 26.2 a sellsword's arm never moved when it attacked.
- Horse and wolf armour can no longer end up in a sellsword's hand.

Full notes: [patchnotes/2.2.0.md](patchnotes/2.2.0.md).

## 2.1.0

Five new keys in Controls, *Sellsword slot 1* to *5* (no key until you pick one), each summon a chosen sellsword
from camp or send it back; put an ally on a slot from its page in the roster. Slots are kept per player on the server.
Full notes: [patchnotes/2.1.0.md](patchnotes/2.1.0.md).

## 2.0.5

A new key in Controls moves the party frames to the next corner of the screen (top left, top right, bottom right,
bottom left). It has no key until you pick one, and the corner is kept between sessions. Full notes:
[patchnotes/2.0.5.md](patchnotes/2.0.5.md).

## 2.0.4

A new key in Controls shows or hides the party frames in the top-left corner; it has no key until you
pick one, and the choice is kept between sessions. Full notes: [patchnotes/2.0.4.md](patchnotes/2.0.4.md).

## 2.0.3

Fixes a server crash on every version when a band was on the Focus order and none of that player's sellswords were
loaded. Full notes: [patchnotes/2.0.3.md](patchnotes/2.0.3.md).

## 2.0.2

On Minecraft 26.3 the roster's tabs, list and buttons respond to left-click again; 26.3 numbers mouse buttons
differently and the roster read the raw number. Full notes: [patchnotes/2.0.2.md](patchnotes/2.0.2.md).

## 2.0.1

The bundled licence file is now `LICENSE_better_with_gold`; its old name contained `|`, which Windows and Android
cannot store, so unpacking or scanning the jar there could fail. Full notes: [patchnotes/2.0.1.md](patchnotes/2.0.1.md).

## 2.0.0

Better With Gold becomes **Remnants | Fellowship**: sellswords, five classes, the command wheel, formations, the
Warbanner, aggro and taunts, downed-not-dead revives, the roster and Chronicle, party frames, and travel-safe
allies. The gold items stay and their recipes are restored. Full notes: [patchnotes/2.0.0.md](patchnotes/2.0.0.md).

## 1.2.3

- Assign registry IDs before constructing items on Minecraft 26.2 and 26.3, fixing the Fabric `Item id not set` startup crash.
- Register items and creative tabs during the registry event on every Forge and NeoForge version, avoiding premature reads of deferred entries.
- Remove the unused JAuml startup dependency; Better With Gold does not use its API. Fabric API remains required for Fabric builds.
- Restore the original item models, textures, translations, and project icon omitted by the earlier MultiLoader conversion.
- Connect equipped reinforced armor to its custom textures on all supported versions.
- Add isolated client boot verification for the actual packaged jars on all nine supported Minecraft/loader combinations.

## 1.2.2

- Add Minecraft 26.3 support (Fabric + NeoForge), matching the existing 26.2 version root.

## 1.2.1

- Fix Fabric startup failure: replace invalid `"fabric": "*"` dependency with `"fabric-api": "*"` in all Fabric `fabric.mod.json` files (1.20.1, 1.21.1, 26.2). `"fabric"` is not a mod id and prevented the game from launching.

## 1.2.0

- Relicensed under Apache License 2.0
- Standardized Apache OSS repo layout with root build aggregator
- Confirmed MultiLoader support: Fabric + Forge (1.20.1), Fabric + NeoForge + Forge (1.21.1), Fabric + NeoForge (26.2)
- Removed template and examplemod clutter
