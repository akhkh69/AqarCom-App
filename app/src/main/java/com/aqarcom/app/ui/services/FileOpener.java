package com.aqarcom.app.ui.services;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.core.content.FileProvider;

import com.aqarcom.app.data.model.ApiError;
import com.aqarcom.app.data.network.ErrorParser;
import com.aqarcom.app.ui.common.Ui;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

public final class FileOpener {
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private FileOpener() {}

    public static void downloadAndOpen(Activity a, View anchor, Call<ResponseBody> call, String fileName, String mime) {
        Ui.snack(anchor, "جارٍ تنزيل الملف…");
        String name = (fileName == null || fileName.trim().isEmpty() ? "document" : fileName).replaceAll("[\\\\/:*?\"<>|]", "_");
        IO.execute(() -> {
            try {
                Response<ResponseBody> res = call.execute();
                if (!res.isSuccessful() || res.body() == null) {
                    ApiError e = ErrorParser.parse(res);
                    MAIN.post(() -> Ui.error(anchor, e));
                    return;
                }
                File dir = new File(a.getCacheDir(), "downloads");
                if (!dir.exists()) dir.mkdirs();
                File out = new File(dir, name);
                try (InputStream in = res.body().byteStream(); OutputStream os = new FileOutputStream(out)) {
                    byte[] buf = new byte[16 * 1024];
                    int n;
                    while ((n = in.read(buf)) != -1) os.write(buf, 0, n);
                }
                MAIN.post(() -> open(a, anchor, out, mime));
            } catch (Exception ex) {
                MAIN.post(() -> Ui.error(anchor, ErrorParser.fromThrowable(ex)));
            }
        });
    }

    private static void open(Activity a, View anchor, File f, String mime) {
        if (a.isFinishing() || a.isDestroyed()) return;
        Uri uri = FileProvider.getUriForFile(a, a.getPackageName() + ".fileprovider", f);
        Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime == null ? "*/*" : mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            a.startActivity(Intent.createChooser(i, f.getName()));
        } catch (ActivityNotFoundException e) {
            Ui.snack(anchor, "لا يوجد تطبيق لفتح هذا الملف");
        }
    }
}
