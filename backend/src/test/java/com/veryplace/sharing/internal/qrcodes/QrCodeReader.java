package com.veryplace.sharing.internal.qrcodes;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.NotFoundException;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Map;
import javax.imageio.ImageIO;

/** Reads a picture like the camera app of a phone. */
final class QrCodeReader {

    private QrCodeReader() {}

    static String read(byte[] picture) throws IOException, ReaderException {
        return read(ImageIO.read(new ByteArrayInputStream(picture)));
    }

    /** @throws NotFoundException when the reader does not see a code */
    static String read(BufferedImage picture) throws ReaderException {
        int width = picture.getWidth();
        int height = picture.getHeight();
        int[] pixels = picture.getRGB(0, 0, width, height, null, 0, width);

        var source = new RGBLuminanceSource(width, height, pixels);
        var hints = Map.of(DecodeHintType.TRY_HARDER, true);

        return new QRCodeReader()
                .decode(new BinaryBitmap(new HybridBinarizer(source)), hints)
                .getText();
    }
}
