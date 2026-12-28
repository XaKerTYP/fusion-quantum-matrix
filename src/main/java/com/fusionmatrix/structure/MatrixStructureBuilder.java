package com.fusionmatrix.structure;

import com.fusionmatrix.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/**
 * Handles:
 * 1. Monumental shell construction (4 Containment Pylons, 4 Capacitor Towers, Ground Power Lines, optional Platform)
 * 2. Dynamic Energy Core sphere growth (Tier 0..8 -> diameter 0..17 blocks) + adaptive plasma beams
 * 3. Dynamic Capacitor Tower plasma column fill levels (0..21 blocks height)
 * 4. 3D Holographic Schematic Preview using DustParticleOptions
 */
public final class MatrixStructureBuilder {

    public static final int CORE_CENTER_Y = 17;
    public static final int TOWER_OFFSET = 24;
    public static final int PLATFORM_HALF = 29;
    private static final int[][] DIAGONALS = { {1, 1}, {1, -1}, {-1, 1}, {-1, -1} };

    private static final DustParticleOptions HOLO_CYAN = new DustParticleOptions(0x00E5FF, 1.35f);
    private static final DustParticleOptions HOLO_SILVER = new DustParticleOptions(0xB0C4DE, 1.20f);
    private static final DustParticleOptions HOLO_GOLD = new DustParticleOptions(0x33FFBB, 1.30f);

    private MatrixStructureBuilder() {}

    public enum BuildMode {
        FULL_COMPLEX("Полный комплекс (с тёмной платформой)"),
        OVERLAY_ONLY("Только надстройка (поверх реактора TechReborn)"),
        CLEAR_MOD_BLOCKS("Демонтаж блоков Fusion Matrix");

        public final String label;

        BuildMode(String label) {
            this.label = label;
        }

        public BuildMode next() {
            BuildMode[] values = values();
            return values[(this.ordinal() + 1) % values.length];
        }
    }

    /**
     * Builds the entire complex shell WITHOUT the Energy Core sphere (the sphere grows dynamically with energy!).
     */
    public static int buildShellOnly(ServerLevel level, BlockPos origin, BuildMode mode) {
        if (mode == BuildMode.CLEAR_MOD_BLOCKS) {
            return clearModBlocks(level, origin);
        }

        int placed = 0;
        if (mode == BuildMode.FULL_COMPLEX) {
            placed += buildDarkPlatformAndReactorBase(level, origin);
        }

        // Controller frame ring (keeps the controller itself intact with its BlockEntity!)
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                placed += setBlock(level, origin.offset(dx, 0, dz), ModBlocks.PYLON_FRAME);
            }
        }

        placed += buildContainmentPylonsShell(level, origin);
        placed += buildCapacitorTowersShell(level, origin);
        placed += buildPowerLines(level, origin);
        return placed;
    }

    /**
     * Full instant build (used by the creative MatrixArchitectItem backup tool).
     */
    public static int buildFullWithMaxCore(ServerLevel level, BlockPos origin, BuildMode mode) {
        if (mode == BuildMode.CLEAR_MOD_BLOCKS) {
            return clearModBlocks(level, origin);
        }
        int placed = buildShellOnly(level, origin, mode);
        placed += setBlock(level, origin, ModBlocks.MATRIX_CONTROLLER);
        updateEnergyCoreSphere(level, origin, 8);
        updateTowerFillLevels(level, origin, 21);
        return placed;
    }

    /**
     * Dynamically scales the central floating Energy Core sphere from tier 0 (empty) to tier 8 (diameter 17 blocks),
     * and adapts the focused plasma beams from the 4 Containment Pylons so they always strike the sphere surface.
     */
    public static void updateEnergyCoreSphere(ServerLevel level, BlockPos origin, int tier) {
        BlockPos center = origin.above(CORE_CENTER_Y);
        int maxRadius = 8;

        // 1. Update sphere voxels (radius = tier: 0 = empty, 1..8 = diameter 3..17)
        for (int dx = -maxRadius; dx <= maxRadius; dx++) {
            for (int dy = -maxRadius; dy <= maxRadius; dy++) {
                for (int dz = -maxRadius; dz <= maxRadius; dz++) {
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist > maxRadius + 0.35) continue;

                    BlockPos pos = center.offset(dx, dy, dz);
                    BlockState existing = level.getBlockState(pos);
                    if (!existing.isAir() && !isCoreOrBeamBlock(existing.getBlock())) {
                        continue; // Never overwrite non-core blocks
                    }

                    if (tier <= 0 || dist > tier + 0.32) {
                        if (!existing.isAir()) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                        continue;
                    }

                    Block target = chooseCoreLayerBlock(dx, dy, dz, dist, tier);
                    if (!existing.is(target)) {
                        level.setBlock(pos, target.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        // 2. Update focused plasma beams from the 8 pylon emitters straight to the current sphere surface
        double outerSurface = tier <= 0 ? 0.0 : (tier + 0.1);
        for (int[] dir : DIAGONALS) {
            int sx = dir[0];
            int sz = dir[1];
            int[][] emitters = {
                { sx * 11, 15, sz * 11 }, // lower emitters activate at tier >= 1
                { sx * 10, 21, sz * 10 }  // upper emitters activate at tier >= 4
            };
            for (int eIdx = 0; eIdx < emitters.length; eIdx++) {
                int[] ec = emitters[eIdx];
                boolean beamActive = (eIdx == 0 && tier >= 1) || (eIdx == 1 && tier >= 4);
                int steps = 18;
                for (int s = 1; s < steps; s++) {
                    double f = s / (double) steps;
                    int bx = (int) Math.round(ec[0] * (1.0 - f));
                    int by = (int) Math.round(ec[1] + (CORE_CENTER_Y - ec[1]) * f);
                    int bz = (int) Math.round(ec[2] * (1.0 - f));
                    double distToCore = Math.sqrt(bx * bx + (by - CORE_CENTER_Y) * (by - CORE_CENTER_Y) + bz * bz);
                    if (distToCore <= outerSurface) continue;

                    BlockPos bp = origin.offset(bx, by, bz);
                    BlockState st = level.getBlockState(bp);
                    if (beamActive) {
                        if (st.isAir()) {
                            level.setBlock(bp, ModBlocks.PLASMA_BEAM.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    } else if (st.is(ModBlocks.PLASMA_BEAM)) {
                        level.setBlock(bp, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private static Block chooseCoreLayerBlock(int dx, int dy, int dz, double dist, int tier) {
        if (tier == 1) {
            return ModBlocks.ENERGY_CORE_HEART;
        }
        if (tier == 2) {
            return dist <= 1.2 ? ModBlocks.ENERGY_CORE_HEART : ModBlocks.ENERGY_CORE_PLASMA;
        }
        double heartR = Math.min(2.3, tier * 0.30);
        double matrixR = Math.min(4.5, tier * 0.56);
        double plasmaR = Math.min(6.5, tier * 0.80);

        if (dist <= heartR) {
            return ModBlocks.ENERGY_CORE_HEART;
        } else if (dist <= matrixR) {
            boolean frameLine = (Math.abs(dx) <= 1 || Math.abs(dy) <= 1 || Math.abs(dz) <= 1)
                || ((dx + dy + dz) & 1) == 0;
            return frameLine ? ModBlocks.ENERGY_CORE_MATRIX : ModBlocks.ENERGY_CORE_PLASMA;
        } else if (dist <= plasmaR) {
            return ModBlocks.ENERGY_CORE_PLASMA;
        } else {
            boolean band = (dy == 0 || dx == 0 || dz == 0) && ((dx + dy + dz) & 1) == 0;
            return band ? ModBlocks.ENERGY_CORE_PLASMA : ModBlocks.ENERGY_CORE_GLASS;
        }
    }

    /**
     * Updates the glowing liquid plasma level inside the 4 corner Capacitor Battery Towers (0..21 rows).
     */
    public static void updateTowerFillLevels(ServerLevel level, BlockPos origin, int filledRows) {
        for (int[] dir : DIAGONALS) {
            int tx = dir[0] * TOWER_OFFSET;
            int tz = dir[1] * TOWER_OFFSET;
            BlockPos base = origin.offset(tx, -1, tz);

            for (int row = 0; row < 21; row++) {
                int y = 2 + row;
                boolean filled = row < filledRows;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos p = base.offset(dx, y, dz);
                        BlockState cur = level.getBlockState(p);
                        if (filled) {
                            boolean corePillar = (dx == 0 && dz == 0) || ((dx + dz + y) & 1) == 0;
                            Block target = corePillar ? ModBlocks.TOWER_PLASMA_COLUMN : ModBlocks.ENERGY_CORE_PLASMA;
                            if (!cur.is(target)) {
                                level.setBlock(p, target.defaultBlockState(), Block.UPDATE_CLIENTS);
                            }
                        } else if (cur.is(ModBlocks.TOWER_PLASMA_COLUMN) || cur.is(ModBlocks.ENERGY_CORE_PLASMA)) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }
    }

    /**
     * Renders a crisp 3D holographic wireframe of the complex around the controller using DustParticleOptions.
     */
    public static void spawnSchematicHologram(ServerLevel level, BlockPos origin, boolean includePlatform) {
        double ox = origin.getX() + 0.5;
        double oy = origin.getY() + 0.5;
        double oz = origin.getZ() + 0.5;

        // 1. Floating Energy Core sphere wireframe (3 orthogonal great circles, radius 8 at y + 17)
        double cy = oy + CORE_CENTER_Y;
        for (int i = 0; i < 24; i++) {
            double a = (i / 24.0) * Math.PI * 2.0;
            double c = Math.cos(a) * 8.0;
            double s = Math.sin(a) * 8.0;
            spawnDot(level, HOLO_CYAN, ox + c, cy, oz + s);
            spawnDot(level, HOLO_CYAN, ox + c, cy + s, oz);
            spawnDot(level, HOLO_CYAN, ox, cy + s, oz + c);
        }

        // 2. Four diagonal Containment Pylon arches + Four Corner Capacitor Towers + Power Lines
        for (int[] dir : DIAGONALS) {
            int sx = dir[0];
            int sz = dir[1];

            // Pylon arch curve
            for (int y = 0; y <= 25; y += 2) {
                double t = Math.max(0.0, (y - 4.0) / 21.0);
                double axialDist = 12.2 + Math.sin(t * Math.PI * 0.82) * 2.2 - (t * t) * 5.2;
                spawnDot(level, HOLO_SILVER, ox + sx * axialDist, oy + y, oz + sz * axialDist);
            }

            // Corner tower 4 vertical ribs
            double tx = ox + sx * TOWER_OFFSET;
            double tz = oz + sz * TOWER_OFFSET;
            for (int y = 0; y <= 26; y += 3) {
                spawnDot(level, HOLO_CYAN, tx - 2, oy + y, tz - 2);
                spawnDot(level, HOLO_CYAN, tx + 2, oy + y, tz - 2);
                spawnDot(level, HOLO_CYAN, tx - 2, oy + y, tz + 2);
                spawnDot(level, HOLO_CYAN, tx + 2, oy + y, tz + 2);
            }

            // Ground power bus line connecting tower to reactor perimeter
            for (int d = 13; d <= 21; d += 2) {
                spawnDot(level, HOLO_GOLD, ox + sx * d, oy - 0.3, oz + sz * d);
            }
        }

        // 3. Optional dark platform perimeter corners
        if (includePlatform) {
            for (int d = -PLATFORM_HALF; d <= PLATFORM_HALF; d += 6) {
                spawnDot(level, HOLO_SILVER, ox + d, oy - 1.2, oz - PLATFORM_HALF);
                spawnDot(level, HOLO_SILVER, ox + d, oy - 1.2, oz + PLATFORM_HALF);
                spawnDot(level, HOLO_SILVER, ox - PLATFORM_HALF, oy - 1.2, oz + d);
                spawnDot(level, HOLO_SILVER, ox + PLATFORM_HALF, oy - 1.2, oz + d);
            }
        }
    }

    /**
     * Spawns subtle pulsating energy particles around the floating Energy Core.
     */
    public static void spawnCorePulseParticles(ServerLevel level, BlockPos origin, int tier) {
        double cx = origin.getX() + 0.5;
        double cy = origin.getY() + CORE_CENTER_Y + 0.5;
        double cz = origin.getZ() + 0.5;

        if (tier <= 0) {
            spawnDot(level, HOLO_CYAN, cx, cy, cz);
            return;
        }
        double r = tier + 0.8;
        for (int i = 0; i < 6; i++) {
            double theta = level.random.nextDouble() * Math.PI * 2.0;
            double phi = Math.acos(2.0 * level.random.nextDouble() - 1.0);
            double px = cx + r * Math.sin(phi) * Math.cos(theta);
            double py = cy + r * Math.cos(phi);
            double pz = cz + r * Math.sin(phi) * Math.sin(theta);
            spawnDot(level, HOLO_CYAN, px, py, pz);
        }
    }

    private static void spawnDot(ServerLevel level, DustParticleOptions particle, double x, double y, double z) {
        level.sendParticles(particle, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
    }

    private static boolean isCoreOrBeamBlock(Block b) {
        return b == ModBlocks.ENERGY_CORE_HEART
            || b == ModBlocks.ENERGY_CORE_MATRIX
            || b == ModBlocks.ENERGY_CORE_PLASMA
            || b == ModBlocks.ENERGY_CORE_GLASS
            || b == ModBlocks.PLASMA_BEAM;
    }

    private static int buildDarkPlatformAndReactorBase(ServerLevel level, BlockPos origin) {
        int count = 0;
        for (int x = -PLATFORM_HALF; x <= PLATFORM_HALF; x++) {
            for (int z = -PLATFORM_HALF; z <= PLATFORM_HALF; z++) {
                count += setBlock(level, origin.offset(x, -2, z), ModBlocks.PLATFORM_PLATING);
                for (int y = -1; y <= 32; y++) {
                    if (x == 0 && y == 0 && z == 0) continue; // Keep controller!
                    BlockPos p = origin.offset(x, y, z);
                    if (!level.getBlockState(p).isAir()) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        for (int x = -19; x <= 19; x++) {
            for (int z = -19; z <= 19; z++) {
                double r = Math.hypot(x, z);
                if (r <= 18.2) {
                    count += setBlock(level, origin.offset(x, -1, z), ModBlocks.PYLON_CASING);
                    if (r >= 6.5 && r <= 16.5) {
                        count += setBlock(level, origin.offset(x, 0, z), ModBlocks.PYLON_CASING);
                    } else if (r > 16.5 && r <= 18.2) {
                        count += setBlock(level, origin.offset(x, 0, z), ModBlocks.PYLON_FRAME);
                    }
                }
            }
        }
        return count;
    }

    private static int buildContainmentPylonsShell(ServerLevel level, BlockPos origin) {
        int count = 0;
        for (int[] dir : DIAGONALS) {
            int sx = dir[0];
            int sz = dir[1];

            for (int y = 0; y <= 3; y++) {
                for (int ox = -2; ox <= 2; ox++) {
                    for (int oz = -2; oz <= 2; oz++) {
                        if (Math.abs(ox) == 2 && Math.abs(oz) == 2) continue;
                        int bx = sx * 12 + ox;
                        int bz = sz * 12 + oz;
                        Block b = (ox == 0 && oz == 0) ? ModBlocks.PYLON_CONDUIT
                                : (Math.abs(ox) == 2 || Math.abs(oz) == 2) ? ModBlocks.PYLON_FRAME
                                : ModBlocks.PYLON_CASING;
                        count += setBlock(level, origin.offset(bx, y, bz), b);
                    }
                }
            }

            for (int y = 4; y <= 25; y++) {
                double t = (y - 4.0) / 21.0;
                double axialDist = 12.2 + Math.sin(t * Math.PI * 0.82) * 2.2 - (t * t) * 5.2;
                int cx = (int) Math.round(sx * axialDist);
                int cz = (int) Math.round(sz * axialDist);

                int thickness = (y < 14) ? 2 : 1;
                for (int ox = -thickness; ox <= thickness; ox++) {
                    for (int oz = -thickness; oz <= thickness; oz++) {
                        if (Math.abs(ox) + Math.abs(oz) > thickness + 1) continue;
                        BlockPos pos = origin.offset(cx + ox, y, cz + oz);
                        Block b;
                        if (ox == 0 && oz == 0) {
                            b = ModBlocks.PYLON_CONDUIT;
                        } else if (Math.abs(ox) == thickness && Math.abs(oz) == thickness) {
                            b = ModBlocks.PYLON_FRAME;
                        } else {
                            b = ModBlocks.PYLON_CASING;
                        }
                        count += setBlock(level, pos, b);
                    }
                }
                count += setBlock(level, origin.offset(cx - sx, y, cz - sz), ModBlocks.PYLON_CONDUIT);
            }

            int[][] emitterCoords = {
                { sx * 11, 15, sz * 11 },
                { sx * 10, 21, sz * 10 }
            };
            for (int[] ec : emitterCoords) {
                BlockPos emitterPos = origin.offset(ec[0], ec[1], ec[2]);
                count += setBlock(level, emitterPos, ModBlocks.PYLON_EMITTER);
                count += setBlock(level, emitterPos.below(), ModBlocks.PYLON_FRAME);
                count += setBlock(level, emitterPos.above(), ModBlocks.PYLON_FRAME);
            }
        }
        return count;
    }

    private static int buildCapacitorTowersShell(ServerLevel level, BlockPos origin) {
        int count = 0;
        for (int[] dir : DIAGONALS) {
            int tx = dir[0] * TOWER_OFFSET;
            int tz = dir[1] * TOWER_OFFSET;
            BlockPos base = origin.offset(tx, -1, tz);

            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    if (Math.abs(dx) == 3 && Math.abs(dz) == 3) continue;
                    count += setBlock(level, base.offset(dx, 0, dz), ModBlocks.TOWER_BASE);
                }
            }
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    count += setBlock(level, base.offset(dx, 1, dz), edge ? ModBlocks.PYLON_CASING : ModBlocks.TOWER_BASE);
                }
            }

            for (int y = 2; y <= 22; y++) {
                boolean isRing = (y == 2 || y == 7 || y == 12 || y == 17 || y == 22);
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        int adx = Math.abs(dx);
                        int adz = Math.abs(dz);
                        BlockPos p = base.offset(dx, y, dz);
                        if (adx == 2 && adz == 2) {
                            count += setBlock(level, p, ModBlocks.TOWER_RING);
                        } else if (adx == 2 || adz == 2) {
                            count += setBlock(level, p, isRing ? ModBlocks.TOWER_RING : ModBlocks.TOWER_GLASS);
                        } else {
                            // Hollow inside — dynamically filled with plasma as energy rises!
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }

            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                    boolean center = (dx == 0 && dz == 0);
                    boolean inner = (Math.abs(dx) <= 1 && Math.abs(dz) <= 1);
                    Block b = center ? ModBlocks.TOWER_TERMINAL
                            : inner ? ModBlocks.ENERGY_CORE_GLASS
                            : ModBlocks.PYLON_CASING;
                    count += setBlock(level, base.offset(dx, 23, dz), b);
                }
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Block b = (dx == 0 && dz == 0) ? ModBlocks.TOWER_TERMINAL : ModBlocks.TOWER_RING;
                    count += setBlock(level, base.offset(dx, 24, dz), b);
                }
            }
            for (int y = 25; y <= 28; y++) {
                count += setBlock(level, base.offset(0, y, 0), ModBlocks.TOWER_ANTENNA);
            }
        }
        return count;
    }

    private static int buildPowerLines(ServerLevel level, BlockPos origin) {
        int count = 0;
        for (int[] dir : DIAGONALS) {
            int sx = dir[0];
            int sz = dir[1];
            int tx = sx * TOWER_OFFSET;
            int tz = sz * TOWER_OFFSET;

            count += setBlock(level, origin.offset(tx - sx * 3, -1, tz), ModBlocks.JUNCTION_TERMINAL);
            count += setBlock(level, origin.offset(tx, -1, tz - sz * 3), ModBlocks.JUNCTION_TERMINAL);
            count += setBlock(level, origin.offset(tx - sx * 3, -1, tz - sz * 3), ModBlocks.JUNCTION_TERMINAL);

            for (int d = 20; d >= 13; d--) {
                int x = sx * d;
                int z = sz * d;
                count += setBlock(level, origin.offset(x, -1, z), ModBlocks.POWER_BUS);
                count += setBlock(level, origin.offset(x - sx, -1, z), ModBlocks.COOLANT_DUCT);
                count += setBlock(level, origin.offset(x, -1, z - sz), ModBlocks.COOLANT_DUCT);
            }
            count += setBlock(level, origin.offset(sx * 13, -1, sz * 13), ModBlocks.JUNCTION_TERMINAL);

            for (int x = TOWER_OFFSET - 4; x >= 11; x--) {
                count += setBlock(level, origin.offset(sx * x, -1, tz - sz), ModBlocks.POWER_BUS);
                count += setBlock(level, origin.offset(sx * x, -1, tz), ModBlocks.COOLANT_DUCT);
            }
            count += setBlock(level, origin.offset(sx * 10, -1, tz - sz), ModBlocks.JUNCTION_TERMINAL);
            for (int z = TOWER_OFFSET - 2; z >= 16; z--) {
                count += setBlock(level, origin.offset(sx * 10, -1, sz * z), ModBlocks.POWER_BUS);
            }

            for (int z = TOWER_OFFSET - 4; z >= 11; z--) {
                count += setBlock(level, origin.offset(tx - sx, -1, sz * z), ModBlocks.POWER_BUS);
                count += setBlock(level, origin.offset(tx, -1, sz * z), ModBlocks.COOLANT_DUCT);
            }
            count += setBlock(level, origin.offset(tx - sx, -1, sz * 10), ModBlocks.JUNCTION_TERMINAL);
            for (int x = TOWER_OFFSET - 2; x >= 16; x--) {
                count += setBlock(level, origin.offset(sx * x, -1, sz * 10), ModBlocks.POWER_BUS);
            }
        }
        return count;
    }

    public static int clearModBlocks(ServerLevel level, BlockPos origin) {
        return clearInternal(level, origin, false);
    }

    public static int clearModBlocksKeepController(ServerLevel level, BlockPos origin) {
        return clearInternal(level, origin, true);
    }

    private static int clearInternal(ServerLevel level, BlockPos origin, boolean keepOrigin) {
        Set<Block> modBlocks = ModBlocks.ALL_BLOCKS_SET;
        int removed = 0;
        for (int x = -PLATFORM_HALF; x <= PLATFORM_HALF; x++) {
            for (int z = -PLATFORM_HALF; z <= PLATFORM_HALF; z++) {
                for (int y = -2; y <= 32; y++) {
                    if (keepOrigin && x == 0 && y == 0 && z == 0) continue;
                    BlockPos pos = origin.offset(x, y, z);
                    if (modBlocks.contains(level.getBlockState(pos).getBlock())) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        removed++;
                    }
                }
            }
        }
        return removed;
    }

    private static int setBlock(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
        return 1;
    }
}
