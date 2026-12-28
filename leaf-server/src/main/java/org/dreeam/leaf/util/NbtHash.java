package org.dreeam.leaf.util;

import java.util.List;
import java.util.Map;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

public final class NbtHash {
    private static final long PRIME = 0x9E3779B97F4A7C15L;

    private NbtHash() {
    }

    public static long unordered(final List<CompoundTag> tags) {
        long hash = tags.size();
        for (final CompoundTag tag : tags) {
            hash += mix(of(tag));
        }
        return mix(hash);
    }

    public static long of(final Tag tag) {
        long hash = tag.getId();
        switch (tag) {
            case CompoundTag compound -> {
                long sum = compound.size();
                for (final Map.Entry<String, Tag> entry : compound.entrySet()) {
                    sum += mix(mix(ofString(entry.getKey())) + of(entry.getValue()));
                }
                hash = step(hash, sum);
            }
            case ListTag list -> {
                for (final Tag element : list) {
                    hash = step(hash, of(element));
                }
            }
            case StringTag string -> hash = step(hash, ofString(string.value()));
            case NumericTag number -> hash = step(hash, Double.doubleToLongBits(number.doubleValue()) ^ mix(number.longValue()));
            case ByteArrayTag array -> {
                for (final byte value : array.getAsByteArray()) {
                    hash = step(hash, value);
                }
            }
            case IntArrayTag array -> {
                for (final int value : array.getAsIntArray()) {
                    hash = step(hash, value);
                }
            }
            case LongArrayTag array -> {
                for (final long value : array.getAsLongArray()) {
                    hash = step(hash, value);
                }
            }
            default -> {
            }
        }
        return mix(hash);
    }

    private static long ofString(final String value) {
        long hash = value.length();
        for (int i = 0, length = value.length(); i < length; ++i) {
            hash = hash * PRIME + value.charAt(i);
        }
        return hash;
    }

    private static long step(final long hash, final long value) {
        return mix(hash * PRIME + value);
    }

    private static long mix(final long value) {
        final long hash = (value ^ (value >>> 32)) * PRIME;
        return hash ^ (hash >>> 29);
    }
}
