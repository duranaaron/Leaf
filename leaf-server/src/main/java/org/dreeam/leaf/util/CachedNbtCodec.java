package org.dreeam.leaf.util;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;

public final class CachedNbtCodec<A> implements Codec<A> {
    private static final int MAX_ENTRIES = 1 << 16;

    private final Codec<A> delegate;
    private final ConcurrentHashMap<Tag, DataResult<? extends Pair<A, ?>>> decoded = new ConcurrentHashMap<>();

    public CachedNbtCodec(final Codec<A> delegate) {
        this.delegate = delegate;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> DataResult<Pair<A, T>> decode(final DynamicOps<T> ops, final T input) {
        if (ops != NbtOps.INSTANCE) {
            return this.delegate.decode(ops, input);
        }
        final Tag tag = (Tag)input;
        final DataResult<? extends Pair<A, ?>> cached = this.decoded.get(tag);
        if (cached != null) {
            return (DataResult<Pair<A, T>>)cached;
        }
        final DataResult<Pair<A, T>> result = this.delegate.decode(ops, input);
        if (result.isSuccess() && this.decoded.size() < MAX_ENTRIES) {
            this.decoded.put(tag.copy(), result);
        }
        return result;
    }

    @Override
    public <T> DataResult<T> encode(final A input, final DynamicOps<T> ops, final T prefix) {
        return this.delegate.encode(input, ops, prefix);
    }

    @Override
    public String toString() {
        return this.delegate.toString();
    }
}
