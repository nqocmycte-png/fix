package dev.cart3r.client.schematic;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * Minimal Sponge Schematic v2/v3 reader.
 * Supports BlockData's palette varints and vanilla block-state properties.
 * Block entities, entities and biome payloads are intentionally not applied.
 */
public final class SpongeSchematicReader {
    private SpongeSchematicReader() {}

    public static List<BlockEntry> read(Path path) throws IOException {
        NbtCompound root;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(
                new GZIPInputStream(Files.newInputStream(path))))) {
            root = readRootCompound(in);
        }

        NbtCompound schematic = root.contains("Schematic") ? root.getCompound("Schematic") : root;
        int width = schematic.getShort("Width");
        int height = schematic.getShort("Height");
        int length = schematic.getShort("Length");
        if (width < 1 || height < 1 || length < 1 ||
                (long) width * height * length > 4_000_000L) {
            throw new IOException("Invalid or excessively large schematic dimensions.");
        }

        NbtCompound paletteTag = schematic.contains("Blocks")
                ? schematic.getCompound("Blocks").getCompound("Palette")
                : schematic.getCompound("Palette");
        byte[] data = schematic.contains("Blocks")
                ? schematic.getCompound("Blocks").getByteArray("Data")
                : schematic.getByteArray("BlockData");

        Map<Integer, BlockState> palette = new HashMap<>();
        for (String key : paletteTag.getKeys()) {
            int id = paletteTag.getInt(key);
            palette.put(id, parseState(key));
        }

        List<Integer> ids = decodeVarInts(data, width * height * length);
        if (ids.size() < width * height * length) throw new IOException("Schematic BlockData is truncated.");

        List<BlockEntry> entries = new ArrayList<>();
        int index = 0;
        // Sponge ordering: x fastest, then z, then y.
        for (int y = 0; y < height; y++) {
            for (int z = 0; z < length; z++) {
                for (int x = 0; x < width; x++) {
                    BlockState state = palette.get(ids.get(index++));
                    if (state != null && !state.isAir()) {
                        entries.add(new BlockEntry(new BlockPos(x, y, z), state));
                    }
                }
            }
        }
        return entries;
    }

    private static BlockState parseState(String input) throws IOException {
        int bracket = input.indexOf('[');
        String blockId = bracket < 0 ? input : input.substring(0, bracket);
        Identifier id = Identifier.tryParse(blockId);
        if (id == null || !Registries.BLOCK.containsId(id))
            throw new IOException("Unknown block in schematic: " + blockId);

        Block block = Registries.BLOCK.get(id);
        BlockState state = block.getDefaultState();
        if (bracket >= 0 && input.endsWith("]")) {
            String props = input.substring(bracket + 1, input.length() - 1);
            if (!props.isBlank()) {
                for (String pair : props.split(",")) {
                    String[] kv = pair.split("=", 2);
                    if (kv.length != 2) continue;
                    Property<?> property = block.getStateManager().getProperty(kv[0].trim());
                    if (property != null) state = applyProperty(state, property, kv[1].trim());
                }
            }
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState applyProperty(
            BlockState state, Property<T> property, String value) {
        Optional<T> parsed = property.parse(value);
        return parsed.map(t -> state.with(property, t)).orElse(state);
    }

    private static List<Integer> decodeVarInts(byte[] bytes, int expected) throws IOException {
        List<Integer> out = new ArrayList<>(expected);
        int value = 0, position = 0;
        for (byte b : bytes) {
            value |= (b & 0x7F) << position;
            if ((b & 0x80) == 0) {
                out.add(value);
                value = 0;
                position = 0;
                if (out.size() == expected) break;
            } else {
                position += 7;
                if (position > 28) throw new IOException("Invalid VarInt in schematic.");
            }
        }
        return out;
    }

    // Small generic NBT reader so the project does not need an extra NBT library.
    private static NbtCompound readRootCompound(DataInputStream in) throws IOException {
        byte type = in.readByte();
        if (type != 10) throw new IOException("Schematic root must be an NBT compound.");
        in.readUTF(); // root name
        return (NbtCompound) readPayload(in, 10, 0);
    }

    private static Object readPayload(DataInputStream in, int type, int depth) throws IOException {
        if (depth > 64) throw new IOException("NBT nesting limit exceeded.");
        return switch (type) {
            case 1 -> in.readByte();
            case 2 -> in.readShort();
            case 3 -> in.readInt();
            case 4 -> in.readLong();
            case 5 -> in.readFloat();
            case 6 -> in.readDouble();
            case 7 -> { int n = checkedLength(in.readInt()); byte[] a = new byte[n]; in.readFully(a); yield a; }
            case 8 -> in.readUTF();
            case 9 -> {
                int child = in.readUnsignedByte(); int n = checkedLength(in.readInt());
                List<Object> list = new ArrayList<>(n);
                for (int i=0;i<n;i++) list.add(readPayload(in, child, depth+1));
                yield list;
            }
            case 10 -> {
                NbtCompound compound = new NbtCompound();
                while (true) {
                    int child = in.readUnsignedByte();
                    if (child == 0) break;
                    String name = in.readUTF();
                    Object value = readPayload(in, child, depth+1);
                    put(compound, name, child, value);
                }
                yield compound;
            }
            case 11 -> { int n = checkedLength(in.readInt()); int[] a = new int[n]; for(int i=0;i<n;i++) a[i]=in.readInt(); yield a; }
            case 12 -> { int n = checkedLength(in.readInt()); long[] a = new long[n]; for(int i=0;i<n;i++) a[i]=in.readLong(); yield a; }
            default -> throw new IOException("Unsupported NBT tag: " + type);
        };
    }

    private static int checkedLength(int n) throws IOException {
        if (n < 0 || n > 16_000_000) throw new IOException("Invalid NBT array/list length.");
        return n;
    }

    // NbtCompound's typed put methods preserve native NBT types.
    private static void put(NbtCompound c, String key, int type, Object v) throws IOException {
        switch (type) {
            case 1 -> c.putByte(key, (Byte)v);
            case 2 -> c.putShort(key, (Short)v);
            case 3 -> c.putInt(key, (Integer)v);
            case 4 -> c.putLong(key, (Long)v);
            case 5 -> c.putFloat(key, (Float)v);
            case 6 -> c.putDouble(key, (Double)v);
            case 7 -> c.putByteArray(key, (byte[])v);
            case 8 -> c.putString(key, (String)v);
            case 9 -> { /* Lists such as Entities and BlockEntities are parsed for stream alignment, but not retained. */ }
            case 10 -> c.put(key, (NbtCompound)v);
            case 11 -> c.putIntArray(key, (int[])v);
            case 12 -> c.putLongArray(key, (long[])v);
        }
    }
}
