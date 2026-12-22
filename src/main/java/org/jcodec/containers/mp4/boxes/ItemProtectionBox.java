package org.jcodec.containers.mp4.boxes;

import java.nio.ByteBuffer;

public class ItemProtectionBox extends NodeBox {
    private int versionFlags;

    public ItemProtectionBox(Header atom) {
        super(atom);
    }

    public static String fourcc() {
        return "ipro";
    }

    @Override
    public void parse(ByteBuffer input) {
        versionFlags = input.getInt();
        int count = input.getShort() & 0xffff;
        for (int i = 0; i < count && input.remaining() >= 8; i++) {
            Box child = parseChildBox(input, factory);
            if (child != null)
                boxes.add(child);
        }
    }

    @Override
    protected void doWrite(ByteBuffer out) {
        out.putInt(versionFlags);
        out.putShort((short) boxes.size());
        super.doWrite(out);
    }

    @Override
    public int estimateSize() {
        return 6 + super.estimateSize();
    }
}
