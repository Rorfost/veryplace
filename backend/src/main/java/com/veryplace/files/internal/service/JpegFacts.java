package com.veryplace.files.internal.service;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * What the first bytes of a JPEG say. Java does not read this.
 *
 * @param orientation how a phone was held, from 1 to 8, as in the EXIF standard. 1 needs no change
 * @param isProgressive such a picture needs much more memory, because it comes in several layers
 */
record JpegFacts(int orientation, boolean isProgressive) {

    private static final JpegFacts NOTHING_SPECIAL = new JpegFacts(1, false);

    private static final int START_OF_JPEG = 0xFFD8;
    private static final int PROGRESSIVE = 0xFFC2;
    private static final int START_OF_PICTURE = 0xFFDA;
    private static final int FACTS_OF_THE_CAMERA = 0xFFE1;

    /** "Exif" and two empty bytes. */
    private static final int LENGTH_OF_NAME = 6;

    private static final int ORIENTATION = 0x0112;
    private static final int LENGTH_OF_ENTRY = 12;

    /** Never fails. For a broken file or another kind of picture, there is nothing special. */
    static JpegFacts read(InputStream content) {
        int orientation = 1;

        try (DataInputStream input = new DataInputStream(content)) {
            if (input.readUnsignedShort() != START_OF_JPEG) {
                return NOTHING_SPECIAL;
            }

            // A JPEG is a row of parts. Each one has a kind and a length. The facts come before the picture.
            while (true) {
                int kind = input.readUnsignedShort();
                int length = input.readUnsignedShort() - 2;

                if (kind == START_OF_PICTURE || length < 0) {
                    return new JpegFacts(orientation, false);
                }

                if (kind == PROGRESSIVE) {
                    return new JpegFacts(orientation, true);
                }

                byte[] part = input.readNBytes(length);

                if (kind == FACTS_OF_THE_CAMERA) {
                    orientation = findOrientation(part);
                }
            }
        } catch (IOException | IndexOutOfBoundsException exception) {
            return new JpegFacts(orientation, false);
        }
    }

    private static int findOrientation(byte[] part) {
        if (part.length < LENGTH_OF_NAME + 8 || part[0] != 'E' || part[1] != 'x') {
            return 1;
        }

        ByteBuffer facts = ByteBuffer.wrap(part, LENGTH_OF_NAME, part.length - LENGTH_OF_NAME)
                .slice();
        facts.order(facts.get(0) == 'I' ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN);

        int start = facts.getInt(4);
        int entries = facts.getShort(start) & 0xFFFF;

        for (int number = 0; number < entries; number++) {
            int entry = start + 2 + number * LENGTH_OF_ENTRY;

            if ((facts.getShort(entry) & 0xFFFF) == ORIENTATION) {
                int orientation = facts.getShort(entry + 8);

                return orientation >= 1 && orientation <= 8 ? orientation : 1;
            }
        }

        return 1;
    }
}
