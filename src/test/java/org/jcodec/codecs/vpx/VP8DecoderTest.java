package org.jcodec.codecs.vpx;

import static org.junit.Assert.assertEquals;

import java.nio.ByteBuffer;

import org.jcodec.common.model.ColorSpace;
import org.jcodec.common.model.Picture;
import org.junit.Test;

public class VP8DecoderTest {
    // Synthetic 16x16 I420 key frames encoded and decoded with libvpx (qmin = qmax = 20).
    // For t = floor(x/4) + floor(y/4) in each plane, Y = 56 + step*t, U = 104 + 10*t, V = 168 - 10*t.
    // The two profiles below encode the same step=6 input and differ only in the frame and filter headers.
    private Picture decodeGradient(boolean simple) {
        byte[] frame = {
                112, 2, 0, -99, 1, 42, 16, 0, 16, 0, 2, 71, 8, -123, -123, -120, -123, -124,
                -120, 12, -126, 2, 117, -86, 2, 12, -67, 56, 0, -2, -13, 127, -4, -41, -65, -57,
                -11, 125, -7, 109, 125, -49, 85, 56, -65, -14, 83, -22, -19, -39, -52, 0 };
        if (simple) {
            frame[0] = 114;
            frame[10] = 18;
        }
        return decode(frame);
    }

    @Test
    public void normalFilterSmoothsLumaAndChromaInBothDirections() {
        Picture p = decodeGradient(false);
        assertEdges(p, 0, 56, 56, 57, 58, 60, 61, 64, 65, 66, 67, 70, 71, 72, 73, 74, 74);
        assertEdges(p, 1, 105, 105, 107, 108, 111, 112, 114, 114);
        assertEdges(p, 2, 168, 168, 166, 164, 161, 159, 157, 157);
    }

    @Test
    public void simpleFilterOnlySmoothsLuma() {
        Picture p = decodeGradient(true);
        assertEdges(p, 0, 56, 56, 56, 57, 60, 62, 62, 64, 67, 69, 69, 70, 73, 74, 74, 74);
        assertEdges(p, 1, 105, 105, 105, 105, 114, 114, 114, 114);
        assertEdges(p, 2, 168, 168, 168, 168, 157, 157, 157, 157);
    }

    @Test
    public void verticalPredictionUsesTheTopBorderSample() {
        // step=10, V_PRED in the first macroblock.
        Picture p = decode(new byte[] {
                112, 2, 0, -99, 1, 42, 16, 0, 16, 0, 1, 71, 8, -123, -123, -120, -123, -124,
                -120, 12, -126, 2, 117, -86, 2, 12, -66, 72, 0, -2, -16, 117, -1, -54, -1, -121,
                -33, -6, 127, -97, -2, -102, -109, -18, 122, -87, -59, -1, -110, -97, 87, 110,
                -50, 96, 0 });
        assertEdges(p, 0, 57, 57, 57, 57, 67, 67, 67, 67, 76, 76, 76, 76, 86, 86, 86, 86);
    }

    @Test
    public void decodesIntra4x4AtTheFrameBoundary() {
        // step=15, B_PRED with no decoded neighbors above or to the left.
        Picture p = decode(new byte[] {
                -48, 2, 0, -99, 1, 42, 16, 0, 16, 0, 0, -57, 8, -123, -123, -120, -123, -124,
                -120, 12, -126, 2, 117, -86, 2, 57, 127, 58, 107, -15, -102, 0, -2, -5, -95,
                -119, -36, -18, -105, 126, 37, 103, 55, -4, 107, -22, 27, -1, -14, 83, -22, -19,
                -39, -52, 0 });
        byte[] y = p.getPlaneData(0);
        assertEquals(56, y[0] + 128);
        assertEquals(72, y[4] + 128);
        assertEquals(70, y[4 * 16] + 128);
        assertEquals(101, y[15] + 128);
        assertEquals(102, y[15 * 16] + 128);
    }

    private Picture decode(byte[] frame) {
        Picture buffer = Picture.create(16, 16, ColorSpace.YUV420);
        return new VP8Decoder().decodeFrame(ByteBuffer.wrap(frame), buffer.getData());
    }

    private void assertEdges(Picture p, int plane, int... expected) {
        byte[] data = p.getPlaneData(plane);
        int width = p.getPlaneWidth(plane);
        assertEquals(expected.length, width);
        for (int i = 0; i < width; i++) {
            assertEquals("row at " + i, expected[i], data[i] + 128);
            assertEquals("column at " + i, expected[i], data[i * width] + 128);
        }
    }
}
