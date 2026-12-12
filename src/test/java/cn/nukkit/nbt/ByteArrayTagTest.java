package cn.nukkit.nbt;

import cn.nukkit.nbt.tag.CompoundTag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ByteArrayTagTest {

    @Test
    void readsArraysAroundTheChunkSize() throws IOException {
        for (int length : new int[]{0, 1, 65, 65536, 65537, 131072, 500_000}) {
            byte[] data = new byte[length];
            new Random(length).nextBytes(data);
            byte[] written = NBTIO.write(new CompoundTag().putByteArray("data", data));
            assertArrayEquals(data, NBTIO.read(written).getByteArray("data"), "length " + length);
        }
    }

    @Test
    void failsOnAnArrayShorterThanItsLength() throws IOException {
        byte[] written = NBTIO.write(new CompoundTag().putByteArray("data", new byte[200_000]));
        byte[] cut = java.util.Arrays.copyOf(written, 1000);
        assertThrows(Exception.class, () -> NBTIO.read(cut));
    }
}
