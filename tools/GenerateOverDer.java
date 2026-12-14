import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.CRC32;
import java.util.zip.GZIPOutputStream;

/**
 * Generates starter Minecraft 1.21.1 .nbt structure templates and worldgen JSONs
 * for the BobQuest: Over Der addon (bobquest_addon).
 *
 * Run from the repository root:
 *   java tools/GenerateOverDer.java
 */
public final class GenerateOverDer {
    private static final int DATA_VERSION_1_21_1 = 3955;
    private static final String MOD_ID = "bobquest_addon";

    private static final Path ROOT = Path.of(".").toAbsolutePath().normalize();
    private static final Path DATA_ADDON = ROOT.resolve("src/main/resources/data").resolve(MOD_ID);
    private static final Path DATA_BOBQUEST = ROOT.resolve("src/main/resources/data/bobquest");

    private GenerateOverDer() {}

    public static void main(String[] args) throws IOException {
        List<StructureSpec> specs = List.of(
                new StructureSpec(
                        "roadside_tollhouse",
                        "#minecraft:has_structure/village_plains",
                        "beard_thin",
                        0,
                        24,
                        8,
                        true,
                        false,
                        buildRoadsideTollhouse()
                ),
                new StructureSpec(
                        "forgotten_chapel",
                        "#minecraft:is_overworld",
                        "beard_thin",
                        0,
                        30,
                        10,
                        true,
                        true,
                        buildForgottenChapel()
                ),
                new StructureSpec(
                        "sunken_crypt",
                        "#minecraft:is_overworld",
                        "beard_box",
                        -3,
                        34,
                        12,
                        true,
                        true,
                        buildSunkenCrypt()
                )
        );

        for (StructureSpec spec : specs) {
            writeNbtStructure(spec);
            writeWorldgenFiles(spec);
        }
        writeBobquestDiscoveryTags(specs);

        System.out.println("Generated " + specs.size() + " starter Over Der structures and worldgen templates.");
    }

    // --- Structure Blueprints ---

    private static StructureBuilder buildRoadsideTollhouse() {
        // 9 wide (x: 0..8), 6 tall (y: 0..5), 9 deep (z: 0..8)
        // Front faces north (z = 0) with a path leading to the doorway.
        StructureBuilder b = new StructureBuilder(9, 6, 9);
        b.fill(0, 0, 0, 8, 5, 8, "minecraft:structure_void");

        // Approach path and foundation (y = 0)
        b.fill(3, 0, 0, 5, 0, 1, "minecraft:dirt_path");
        b.fill(1, 0, 2, 7, 0, 7, "minecraft:cobblestone");
        b.fill(2, 0, 3, 6, 0, 6, "minecraft:oak_planks");

        // Interior air
        b.fill(2, 1, 3, 6, 3, 6, "minecraft:air");

        // Stone base walls (y = 1) and timber upper walls (y = 2..3)
        b.hollowWalls(1, 1, 2, 7, 1, 7, "minecraft:cobblestone");
        b.hollowWalls(1, 2, 2, 7, 3, 7, "minecraft:oak_planks");

        // Oak log corner pillars
        for (int x : new int[]{1, 7}) {
            for (int z : new int[]{2, 7}) {
                b.fill(x, 1, z, x, 3, z, "minecraft:oak_log", Map.of("axis", "y"));
            }
        }

        // Front doorway at x = 4, z = 2
        b.set(4, 1, 2, "minecraft:air");
        b.set(4, 2, 2, "minecraft:air");
        b.set(3, 2, 1, "minecraft:lantern", Map.of("hanging", "false", "waterlogged", "false"));

        // Side windows
        b.set(1, 2, 4, "minecraft:glass");
        b.set(1, 2, 5, "minecraft:glass");
        b.set(7, 2, 4, "minecraft:glass");
        b.set(7, 2, 5, "minecraft:glass");
        b.set(4, 2, 7, "minecraft:glass");

        // Interior furnishings + Loot Chest
        b.set(2, 1, 6, "minecraft:crafting_table");
        b.set(6, 1, 6, "minecraft:barrel", Map.of("facing", "up", "open", "false"));
        b.setChest(4, 1, 6, "south", MOD_ID + ":chests/roadside_tollhouse");
        b.set(4, 3, 4, "minecraft:lantern", Map.of("hanging", "true", "waterlogged", "false"));

        // Pitched oak roof (y = 4..5)
        b.fill(1, 4, 2, 7, 4, 2, "minecraft:oak_stairs", stairProps("south"));
        b.fill(1, 4, 7, 7, 4, 7, "minecraft:oak_stairs", stairProps("north"));
        b.fill(1, 4, 3, 7, 4, 6, "minecraft:oak_planks");
        b.fill(2, 4, 3, 6, 4, 6, "minecraft:air"); // headroom under roof
        b.fill(1, 5, 3, 7, 5, 3, "minecraft:oak_stairs", stairProps("south"));
        b.fill(1, 5, 6, 7, 5, 6, "minecraft:oak_stairs", stairProps("north"));
        b.fill(1, 5, 4, 7, 5, 5, "minecraft:oak_slab", Map.of("type", "bottom", "waterlogged", "false"));

        return b;
    }

    private static StructureBuilder buildForgottenChapel() {
        // 9 wide (x: 0..8), 7 tall (y: 0..6), 11 deep (z: 0..10)
        StructureBuilder b = new StructureBuilder(9, 7, 11);
        b.fill(0, 0, 0, 8, 6, 10, "minecraft:structure_void");

        // Floor & entry steps
        b.fill(3, 0, 0, 5, 0, 1, "minecraft:cobblestone");
        b.fill(1, 0, 2, 7, 0, 9, "minecraft:stone_bricks");
        b.fill(2, 0, 3, 6, 0, 8, "minecraft:mossy_stone_bricks");
        b.fill(2, 1, 3, 6, 4, 8, "minecraft:air");

        // Stone brick nave walls
        b.hollowWalls(1, 1, 2, 7, 4, 9, "minecraft:stone_bricks");
        // Buttresses
        for (int z : new int[]{2, 5, 9}) {
            b.fill(1, 1, z, 1, 4, z, "minecraft:chiseled_stone_bricks");
            b.fill(7, 1, z, 7, 4, z, "minecraft:chiseled_stone_bricks");
        }

        // Entrance arch at z = 2
        b.fill(3, 1, 2, 5, 3, 2, "minecraft:air");
        b.set(3, 3, 2, "minecraft:stone_brick_stairs", stairProps("east", "top"));
        b.set(5, 3, 2, "minecraft:stone_brick_stairs", stairProps("west", "top"));

        // Windows
        for (int z : new int[]{4, 7}) {
            b.set(1, 2, z, "minecraft:glass");
            b.set(1, 3, z, "minecraft:glass");
            b.set(7, 2, z, "minecraft:glass");
            b.set(7, 3, z, "minecraft:glass");
        }

        // Pews, altar, lantern, and crypt-side offering chest
        b.fill(2, 1, 4, 3, 1, 4, "minecraft:oak_stairs", stairProps("south"));
        b.fill(5, 1, 4, 6, 1, 4, "minecraft:oak_stairs", stairProps("south"));
        b.fill(2, 1, 6, 3, 1, 6, "minecraft:oak_stairs", stairProps("south"));
        b.fill(5, 1, 6, 6, 1, 6, "minecraft:oak_stairs", stairProps("south"));

        b.fill(3, 1, 8, 5, 1, 8, "minecraft:chiseled_stone_bricks");
        b.set(4, 2, 8, "minecraft:lantern", Map.of("hanging", "false", "waterlogged", "false"));
        b.setChest(4, 1, 7, "north", MOD_ID + ":chests/forgotten_chapel");

        // Gable roof (y = 5..6)
        b.fill(1, 5, 2, 1, 5, 9, "minecraft:stone_brick_stairs", stairProps("east"));
        b.fill(7, 5, 2, 7, 5, 9, "minecraft:stone_brick_stairs", stairProps("west"));
        b.fill(2, 5, 2, 6, 5, 9, "minecraft:oak_planks");
        b.fill(2, 5, 3, 6, 5, 8, "minecraft:air");
        b.fill(2, 6, 2, 2, 6, 9, "minecraft:stone_brick_stairs", stairProps("east"));
        b.fill(6, 6, 2, 6, 6, 9, "minecraft:stone_brick_stairs", stairProps("west"));
        b.fill(3, 6, 2, 5, 6, 9, "minecraft:stone_brick_slab", Map.of("type", "bottom", "waterlogged", "false"));

        return b;
    }

    private static StructureBuilder buildSunkenCrypt() {
        // 11 wide (x: 0..10), 7 tall (y: 0..6), 11 deep (z: 0..10)
        // Designed with start_height = -3 so y=0..3 is underground and y=4..6 is the surface ruin arch.
        StructureBuilder b = new StructureBuilder(11, 7, 11);
        b.fill(0, 0, 0, 10, 6, 10, "minecraft:structure_void");

        // Underground crypt box (y = 0..3)
        b.fill(1, 0, 1, 9, 0, 9, "minecraft:deepslate_bricks");
        b.fill(1, 1, 1, 9, 3, 9, "minecraft:air");
        b.hollowWalls(1, 1, 1, 9, 3, 9, "minecraft:deepslate_bricks");
        b.fill(1, 4, 1, 9, 4, 9, "minecraft:stone_bricks");

        // Corner pillars & alcoves
        for (int x : new int[]{2, 8}) {
            for (int z : new int[]{2, 8}) {
                b.fill(x, 1, z, x, 3, z, "minecraft:polished_deepslate");
            }
        }

        // Surface entrance pavilion (y = 4..6, z = 1..4, x = 3..7)
        b.fill(3, 4, 1, 7, 6, 4, "minecraft:air");
        b.fill(3, 4, 1, 3, 5, 4, "minecraft:stone_bricks");
        b.fill(7, 4, 1, 7, 5, 4, "minecraft:stone_bricks");
        b.fill(3, 4, 4, 7, 5, 4, "minecraft:stone_bricks");
        b.fill(3, 6, 1, 7, 6, 4, "minecraft:stone_brick_slab", Map.of("type", "bottom", "waterlogged", "false"));
        b.fill(4, 4, 1, 6, 5, 1, "minecraft:air");

        // Stairwell descending from z = 1 (y = 4) into crypt (z = 4, y = 1)
        b.fill(4, 4, 1, 6, 4, 3, "minecraft:air");
        b.fill(4, 3, 2, 6, 3, 3, "minecraft:stone_brick_stairs", stairProps("south"));
        b.fill(4, 2, 3, 6, 2, 3, "minecraft:stone_brick_stairs", stairProps("south"));
        b.fill(4, 1, 4, 6, 1, 4, "minecraft:stone_brick_stairs", stairProps("south"));
        b.set(4, 3, 1, "minecraft:air");
        b.set(5, 3, 1, "minecraft:air");
        b.set(6, 3, 1, "minecraft:air");

        // Lighting, sarcophagus & crypt chest
        b.set(3, 3, 5, "minecraft:soul_lantern", Map.of("hanging", "true", "waterlogged", "false"));
        b.set(7, 3, 5, "minecraft:soul_lantern", Map.of("hanging", "true", "waterlogged", "false"));
        b.set(5, 3, 8, "minecraft:soul_lantern", Map.of("hanging", "true", "waterlogged", "false"));
        b.set(5, 1, 7, "minecraft:chiseled_deepslate");
        b.setChest(5, 1, 8, "north", MOD_ID + ":chests/sunken_crypt");

        return b;
    }

    private static Map<String, String> stairProps(String facing) {
        return stairProps(facing, "bottom");
    }

    private static Map<String, String> stairProps(String facing, String half) {
        return Map.of(
                "facing", facing,
                "half", half,
                "shape", "straight",
                "waterlogged", "false"
        );
    }

    // --- File Writers ---

    private static void writeNbtStructure(StructureSpec spec) throws IOException {
        Path out = DATA_ADDON.resolve("structure").resolve(spec.name() + ".nbt");
        Files.createDirectories(out.getParent());
        byte[] nbtBytes = spec.builder().toGzippedNbt();
        Files.write(out, nbtBytes);
    }

    private static void writeWorldgenFiles(StructureSpec spec) throws IOException {
        String id = MOD_ID + ":" + spec.name();

        writeJson(
                DATA_ADDON.resolve("worldgen/structure").resolve(spec.name() + ".json"),
                """
                {
                  "type": "minecraft:jigsaw",
                  "biomes": "%s",
                  "step": "surface_structures",
                  "spawn_overrides": {},
                  "terrain_adaptation": "%s",
                  "start_pool": "%s:start",
                  "size": 1,
                  "start_height": {
                    "absolute": %d
                  },
                  "project_start_to_heightmap": "WORLD_SURFACE_WG",
                  "max_distance_from_center": 80,
                  "use_expansion_hack": false
                }
                """.formatted(spec.biomes(), spec.terrainAdaptation(), id, spec.startY())
        );

        long salt = crc32Salt(spec.name());
        writeJson(
                DATA_ADDON.resolve("worldgen/structure_set").resolve(spec.name() + ".json"),
                """
                {
                  "structures": [
                    {
                      "structure": "%s",
                      "weight": 1
                    }
                  ],
                  "placement": {
                    "type": "minecraft:random_spread",
                    "spacing": %d,
                    "separation": %d,
                    "salt": %d,
                    "exclusion_zone": {
                      "other_set": "minecraft:villages",
                      "chunk_count": 4
                    }
                  }
                }
                """.formatted(id, spec.spacing(), spec.separation(), salt)
        );

        writeJson(
                DATA_ADDON.resolve("worldgen/template_pool").resolve(spec.name()).resolve("start.json"),
                """
                {
                  "fallback": "minecraft:empty",
                  "elements": [
                    {
                      "weight": 1,
                      "element": {
                        "element_type": "minecraft:single_pool_element",
                        "location": "%s",
                        "processors": "minecraft:empty",
                        "projection": "rigid"
                      }
                    }
                  ]
                }
                """.formatted(id)
        );
    }

    private static void writeBobquestDiscoveryTags(List<StructureSpec> specs) throws IOException {
        List<String> discoverable = specs.stream()
                .filter(StructureSpec::discoverable)
                .map(s -> MOD_ID + ":" + s.name())
                .toList();
        writeTag(DATA_BOBQUEST.resolve("tags/worldgen/structure/discoverable.json"), discoverable);

        List<String> dungeons = specs.stream()
                .filter(StructureSpec::dungeon)
                .map(s -> MOD_ID + ":" + s.name())
                .toList();
        writeTag(DATA_BOBQUEST.resolve("tags/worldgen/structure/dungeons.json"), dungeons);
    }

    private static void writeTag(Path path, List<String> values) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"replace\": false,\n  \"values\": [\n");
        for (int i = 0; i < values.size(); i++) {
            sb.append("    \"").append(values.get(i)).append("\"");
            if (i + 1 < values.size()) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("  ]\n}\n");
        writeJson(path, sb.toString());
    }

    private static void writeJson(Path path, String content) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }

    private static long crc32Salt(String name) {
        CRC32 crc = new CRC32();
        crc.update(name.getBytes(StandardCharsets.UTF_8));
        return crc.getValue() & 0x7FFFFFFFL;
    }

    private record StructureSpec(
            String name,
            String biomes,
            String terrainAdaptation,
            int startY,
            int spacing,
            int separation,
            boolean discoverable,
            boolean dungeon,
            StructureBuilder builder
    ) {}

    // --- Minimal NBT Structure Builder & Binary Writer ---

    private static final class StructureBuilder {
        private final int sx;
        private final int sy;
        private final int sz;
        private final Map<BlockStateKey, Integer> paletteIndex = new LinkedHashMap<>();
        private final List<BlockStateKey> palette = new ArrayList<>();
        private final BlockEntry[][][] grid;

        StructureBuilder(int sx, int sy, int sz) {
            this.sx = sx;
            this.sy = sy;
            this.sz = sz;
            this.grid = new BlockEntry[sx][sy][sz];
        }

        void set(int x, int y, int z, String blockId) {
            set(x, y, z, blockId, Map.of(), null);
        }

        void set(int x, int y, int z, String blockId, Map<String, String> props) {
            set(x, y, z, blockId, props, null);
        }

        void setChest(int x, int y, int z, String facing, String lootTable) {
            Map<String, String> props = Map.of("facing", facing, "type", "single", "waterlogged", "false");
            Map<String, String> nbt = Map.of("id", "minecraft:chest", "LootTable", lootTable);
            set(x, y, z, "minecraft:chest", props, nbt);
        }

        private void set(int x, int y, int z, String blockId, Map<String, String> props, Map<String, String> blockEntityNbt) {
            BlockStateKey key = new BlockStateKey(blockId, new TreeMap<>(props));
            int state = paletteIndex.computeIfAbsent(key, k -> {
                palette.add(k);
                return palette.size() - 1;
            });
            grid[x][y][z] = new BlockEntry(x, y, z, state, blockEntityNbt);
        }

        void fill(int x0, int y0, int z0, int x1, int y1, int z1, String blockId) {
            fill(x0, y0, z0, x1, y1, z1, blockId, Map.of());
        }

        void fill(int x0, int y0, int z0, int x1, int y1, int z1, String blockId, Map<String, String> props) {
            for (int x = x0; x <= x1; x++) {
                for (int y = y0; y <= y1; y++) {
                    for (int z = z0; z <= z1; z++) {
                        set(x, y, z, blockId, props);
                    }
                }
            }
        }

        void hollowWalls(int x0, int y0, int z0, int x1, int y1, int z1, String blockId) {
            for (int x = x0; x <= x1; x++) {
                for (int y = y0; y <= y1; y++) {
                    for (int z = z0; z <= z1; z++) {
                        if (x == x0 || x == x1 || z == z0 || z == z1) {
                            set(x, y, z, blockId);
                        }
                    }
                }
            }
        }

        byte[] toGzippedNbt() throws IOException {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(raw);

            // Root TAG_Compound ""
            out.writeByte(10);
            out.writeUTF("");

            writeIntTag(out, "DataVersion", DATA_VERSION_1_21_1);
            writeIntListTag(out, "size", List.of(sx, sy, sz));

            // palette: TAG_List of TAG_Compound
            out.writeByte(9);
            out.writeUTF("palette");
            out.writeByte(10);
            out.writeInt(palette.size());
            for (BlockStateKey key : palette) {
                writeStringTag(out, "Name", key.name());
                if (!key.properties().isEmpty()) {
                    out.writeByte(10);
                    out.writeUTF("Properties");
                    for (Map.Entry<String, String> e : key.properties().entrySet()) {
                        writeStringTag(out, e.getKey(), e.getValue());
                    }
                    out.writeByte(0);
                }
                out.writeByte(0);
            }

            // blocks: TAG_List of TAG_Compound
            List<BlockEntry> entries = new ArrayList<>();
            for (int x = 0; x < sx; x++) {
                for (int y = 0; y < sy; y++) {
                    for (int z = 0; z < sz; z++) {
                        if (grid[x][y][z] != null) {
                            entries.add(grid[x][y][z]);
                        }
                    }
                }
            }
            out.writeByte(9);
            out.writeUTF("blocks");
            out.writeByte(10);
            out.writeInt(entries.size());
            for (BlockEntry e : entries) {
                writeIntListTag(out, "pos", List.of(e.x(), e.y(), e.z()));
                writeIntTag(out, "state", e.state());
                if (e.nbt() != null && !e.nbt().isEmpty()) {
                    out.writeByte(10);
                    out.writeUTF("nbt");
                    for (Map.Entry<String, String> prop : e.nbt().entrySet()) {
                        writeStringTag(out, prop.getKey(), prop.getValue());
                    }
                    out.writeByte(0);
                }
                out.writeByte(0);
            }

            // entities: empty TAG_List
            out.writeByte(9);
            out.writeUTF("entities");
            out.writeByte(0);
            out.writeInt(0);

            // End root compound
            out.writeByte(0);
            out.flush();

            ByteArrayOutputStream gzOut = new ByteArrayOutputStream();
            try (GZIPOutputStream gz = new GZIPOutputStream(gzOut)) {
                gz.write(raw.toByteArray());
            }
            return gzOut.toByteArray();
        }

        private static void writeIntTag(DataOutputStream out, String name, int val) throws IOException {
            out.writeByte(3);
            out.writeUTF(name);
            out.writeInt(val);
        }

        private static void writeStringTag(DataOutputStream out, String name, String val) throws IOException {
            out.writeByte(8);
            out.writeUTF(name);
            out.writeUTF(val);
        }

        private static void writeIntListTag(DataOutputStream out, String name, List<Integer> vals) throws IOException {
            out.writeByte(9);
            out.writeUTF(name);
            out.writeByte(3);
            out.writeInt(vals.size());
            for (int v : vals) {
                out.writeInt(v);
            }
        }
    }

    private record BlockStateKey(String name, TreeMap<String, String> properties) {}

    private record BlockEntry(int x, int y, int z, int state, Map<String, String> nbt) {}
}
