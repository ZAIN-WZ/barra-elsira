package com.sira.menbarra.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.UUID;

public class ImageStore {
    public static String save(Context c, Uri uri) {
        try {
            InputStream in = c.getContentResolver().openInputStream(uri);
            if (in == null) return null;
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(in, null, bounds);
            in.close();
            int sample = 1;
            int max = Math.max(bounds.outWidth, bounds.outHeight);
            while (max / sample > 1400) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            in = c.getContentResolver().openInputStream(uri);
            Bitmap bmp = BitmapFactory.decodeStream(in, null, opts);
            if (in != null) in.close();
            if (bmp == null) return null;
            try {
                in = c.getContentResolver().openInputStream(uri);
                ExifInterface exif = new ExifInterface(in);
                int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                int deg = 0;
                if (orientation == ExifInterface.ORIENTATION_ROTATE_90) deg = 90;
                else if (orientation == ExifInterface.ORIENTATION_ROTATE_180) deg = 180;
                else if (orientation == ExifInterface.ORIENTATION_ROTATE_270) deg = 270;
                if (deg != 0) {
                    Matrix m = new Matrix(); m.postRotate(deg);
                    Bitmap rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
                    if (rotated != bmp) bmp.recycle();
                    bmp = rotated;
                }
                in.close();
            } catch (Exception ignored) {}
            File dir = new File(c.getFilesDir(), "siras");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, "sira_" + UUID.randomUUID().toString().replace("-", "") + ".jpg");
            FileOutputStream out = new FileOutputStream(f);
            bmp.compress(Bitmap.CompressFormat.JPEG, 84, out);
            out.close();
            bmp.recycle();
            return f.getAbsolutePath();
        } catch (Exception e) { return null; }
    }

    public static Bitmap load(String path) {
        if (path == null || path.trim().isEmpty()) return null;
        try { return BitmapFactory.decodeFile(path); } catch (Exception e) { return null; }
    }

    public static void delete(String path) {
        if (path == null || path.trim().isEmpty()) return;
        try { new File(path).delete(); } catch (Exception ignored) {}
    }

    public static String fileName(String path) {
        if (path == null) return "";
        int i = path.lastIndexOf('/');
        return i >= 0 ? path.substring(i + 1) : path;
    }

    public static String base64(Bitmap bmp) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.JPEG, 80, out);
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    }
}
