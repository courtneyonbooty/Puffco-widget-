package com.zeus.peakwidget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.EncodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Collections;
import java.util.EnumMap;

final class CurveQr {
    CurveQr() {
    }

    static String decode(LuminanceSource luminanceSource) throws Exception {
        EnumMap enumMap = new EnumMap(DecodeHintType.class);
        enumMap.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        enumMap.put(DecodeHintType.POSSIBLE_FORMATS, Collections.singletonList(BarcodeFormat.QR_CODE));
        String text = new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(luminanceSource)), enumMap).getText();
        CurveProgramStore.parse(text);
        return text;
    }

    static Bitmap image(String str) throws Exception {
        CurveProgramStore.parse(str);
        EnumMap enumMap = new EnumMap(EncodeHintType.class);
        enumMap.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        enumMap.put(EncodeHintType.MARGIN, 3);
        BitMatrix bitMatrixEncode = new QRCodeWriter().encode(str, BarcodeFormat.QR_CODE, 720, 720, enumMap);
        Bitmap bitmapCreateBitmap = Bitmap.createBitmap(720, 720, Bitmap.Config.ARGB_8888);
        int[] iArr = new int[518400];
        for (int i = 0; i < 720; i++) {
            for (int i2 = 0; i2 < 720; i2++) {
                iArr[(i * 720) + i2] = bitMatrixEncode.get(i2, i) ? -16777216 : -1;
            }
        }
        bitmapCreateBitmap.setPixels(iArr, 0, 720, 0, 0, 720, 720);
        return bitmapCreateBitmap;
    }

    static String readImage(Context context, Uri uri) throws Exception {
        InputStream inputStreamOpenInputStream = context.getContentResolver().openInputStream(uri);
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            try {
                byte[] bArr = new byte[8192];
                while (true) {
                    int i = inputStreamOpenInputStream.read(bArr);
                    if (i == -1) {
                        byte[] byteArray = byteArrayOutputStream.toByteArray();
                        byteArrayOutputStream.close();
                        if (inputStreamOpenInputStream != null) {
                            inputStreamOpenInputStream.close();
                        }
                        BitmapFactory.Options options = new BitmapFactory.Options();
                        int i2 = 1;
                        options.inJustDecodeBounds = true;
                        BitmapFactory.decodeByteArray(byteArray, 0, byteArray.length, options);
                        while (true) {
                            if (options.outWidth / i2 <= 2048 && options.outHeight / i2 <= 2048) {
                                break;
                            }
                            i2 *= 2;
                        }
                        BitmapFactory.Options options2 = new BitmapFactory.Options();
                        options2.inSampleSize = i2;
                        Bitmap bitmapDecodeByteArray = BitmapFactory.decodeByteArray(byteArray, 0, byteArray.length, options2);
                        if (bitmapDecodeByteArray == null) {
                            throw new IllegalArgumentException("Cannot read image");
                        }
                        int width = bitmapDecodeByteArray.getWidth();
                        int height = bitmapDecodeByteArray.getHeight();
                        int[] iArr = new int[width * height];
                        bitmapDecodeByteArray.getPixels(iArr, 0, width, 0, 0, width, height);
                        bitmapDecodeByteArray.recycle();
                        return decode(new RGBLuminanceSource(width, height, iArr));
                    }
                    if (byteArrayOutputStream.size() + i > 10485760) {
                        throw new IllegalArgumentException("Image is too large");
                    }
                    byteArrayOutputStream.write(bArr, 0, i);
                }
            } finally {
            }
        } catch (Throwable th) {
            if (inputStreamOpenInputStream != null) {
                try {
                    inputStreamOpenInputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }
}
