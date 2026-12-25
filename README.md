### <p align=right>[`→` CurseForge](https://www.curseforge.com/minecraft/mc-mods/knowledges)&ensp;[`→` Modrinth](https://modrinth.com/mod/knowledges)</p>

# Aperture HUD

Aperture HUD shows block and entity information around the crosshair. This branch is a client-side preview for Minecraft 26.3 on Fabric and NeoForge. It does not require Equator.

- Hold your aim to see health, crop growth or furnace status. Keep looking for distance and armor, estimated mining time with your current tool (clock) or remaining burn time (flame).
- A pickaxe with a plus sign shows the minimum tier needed for drops.
- In singleplayer, lit furnaces show cooking progress and remaining burn time. Without server data, only the flame state is available.
- Optional: install [Jade](https://modrinth.com/mod/jade) on the client and server for furnace progress, input, fuel, output and container previews. Hold your aim or sneak to see items. Pinned tooltips and unsupported plugin details stay in Jade.
- Enable advanced tooltips (F3 + H) to show block coordinates unless the server hides them.
- Hold the sneak key to skip the delay, inspect fluids and show armor durability.
- Adaptive scans during the normal hover delay. Corners frame blocks, rings measure health, growth and mining, and side gauges track furnaces and fluids. Sneak to skip the scan.
- Moving along a wall or between related blocks, such as different ores or furnaces, updates the readout without scanning again.
- With Attack Indicator set to Crosshair, the inner rails fill as your weapon recharges. Gold marks indicate a ready attack.
- Narrow Digits is on by default. Toggle Narrow Letters and Narrow Digits independently in the Aperture HUD settings.

The [1.20.2 branch](https://github.com/KessokuTeaTime/Aperture-HUD/tree/fabric/1.20.2) retains the previous configuration screen and extension API. They are not available in this preview.

## License

**Aperture HUD** is licensed under the **[GNU General Public License v3.](LICENSE)**
