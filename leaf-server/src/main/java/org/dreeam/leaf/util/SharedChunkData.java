package org.dreeam.leaf.util;

import ca.spottedleaf.moonrise.common.util.TickThread;
import java.util.function.Function;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;

public final class SharedChunkData {
    private static final boolean ENABLED = !Boolean.getBoolean("Leaf.noSharedChunkData");

    private static final int FIELDS = 5;

    private final Object[] storage;
    private final int writes;
    private byte[] buffer;

    private SharedChunkData(final LevelChunkSection[] sections) {
        this.writes = countWrites(sections);
        this.storage = new Object[sections.length * FIELDS];
        int index = 0;
        for (final LevelChunkSection section : sections) {
            this.storage[index++] = section;
            this.storage[index++] = section.getStates();
            this.storage[index++] = section.getStates().data;
            this.storage[index++] = section.getBiomes();
            this.storage[index++] = ((PalettedContainer<?>)section.getBiomes()).data;
        }
    }

    public static byte[] get(final LevelChunk chunk, final Function<LevelChunk, byte[]> builder) {
        if (!ENABLED || !TickThread.isTickThread()) {
            return builder.apply(chunk);
        }
        final LevelChunkSection[] sections = chunk.getSections();
        final SharedChunkData known = chunk.leaf$sharedData;
        if (known != null && known.buffer != null && known.matches(sections)) {
            return known.buffer;
        }
        final SharedChunkData data = new SharedChunkData(sections);
        data.buffer = builder.apply(chunk);
        chunk.leaf$sharedData = data;
        chunk.getLevel().leaf$recentChunkData.add(data);
        return data.buffer;
    }

    private boolean matches(final LevelChunkSection[] sections) {
        if (sections.length * FIELDS != this.storage.length) {
            return false;
        }
        int index = 0;
        for (final LevelChunkSection section : sections) {
            if (this.storage[index++] != section
                || this.storage[index++] != section.getStates()
                || this.storage[index++] != section.getStates().data
                || this.storage[index++] != section.getBiomes()
                || this.storage[index++] != ((PalettedContainer<?>)section.getBiomes()).data) {
                return false;
            }
        }
        return this.writes == countWrites(sections);
    }

    private static int countWrites(final LevelChunkSection[] sections) {
        int ret = 0;
        for (final LevelChunkSection section : sections) {
            ret += section.getStates().leaf$writes + ((PalettedContainer<?>)section.getBiomes()).leaf$writes;
        }
        return ret;
    }

    public static final class Recent {
        private static final int LIMIT = 2048;

        private final SharedChunkData[] entries = new SharedChunkData[LIMIT];
        private int next;

        private void add(final SharedChunkData data) {
            final SharedChunkData oldest = this.entries[this.next];
            if (oldest != null) {
                oldest.buffer = null;
            }
            this.entries[this.next] = data;
            this.next = (this.next + 1) % LIMIT;
        }
    }
}
