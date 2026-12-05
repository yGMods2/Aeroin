package com.gmods.dialogmaker;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/** Salva os arquivos gerados em Download/DialogMaker. */
public class Exporter {

    public static final String FOLDER = "DialogMaker";

    /** Retorna o caminho legivel onde o arquivo foi salvo. */
    public static String save(Context ctx, String fileName, byte[] data) throws IOException {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = ctx.getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            v.put(MediaStore.MediaColumns.MIME_TYPE, "application/zip");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER);
            Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (uri == null) throw new IOException("MediaStore recusou o arquivo");
            OutputStream os = cr.openOutputStream(uri);
            if (os == null) throw new IOException("Nao foi possivel abrir " + uri);
            try {
                os.write(data);
            } finally {
                os.close();
            }
            return "Download/" + FOLDER + "/" + fileName;
        }

        File dir = new File(Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS), FOLDER);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Nao foi possivel criar " + dir);
        }
        File out = new File(dir, fileName);
        FileOutputStream fos = new FileOutputStream(out);
        try {
            fos.write(data);
        } finally {
            fos.close();
        }
        return out.getAbsolutePath();
    }
}
