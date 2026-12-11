package app.pdftotxt;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.format.Formatter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;

/** Lists the debug logs: view, share, save to a folder, delete. */
public class LogActivity extends BaseActivity {
    private static final String TAG = "Logs";
    private static final int SAVE_LOG = 1;
    private static final String KEY_PENDING = "pending";
    private static final int VIEW_LIMIT = 256 * 1024;

    private LinearLayout list;
    private String pendingSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) pendingSave = savedInstanceState.getString(KEY_PENDING);
        LinearLayout content = column();
        header(content, getString(R.string.logs_title), true, null);
        TextView info = label(getString(R.string.debug_info), 13, MUTED, false);
        info.setPadding(0, dp(8), 0, dp(8));
        content.addView(info);
        button(getString(R.string.log_delete_all), content, this::confirmDeleteAll);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, dp(12), 0, 0);
        content.addView(list);
        screen(content, null);
    }

    @Override
    protected void onResume() {
        super.onResume();
        DebugLog.flush();
        fillList();
    }

    private void fillList() {
        list.removeAllViews();
        List<File> files = DebugLog.files(this);
        if (files.isEmpty()) {
            list.addView(label(getString(R.string.logs_empty), 15, MUTED, false));
            return;
        }
        DateFormat format = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM, Ui.locale(this));
        for (File file : files) {
            LinearLayout card = card(list);
            TextView name = label(file.getName(), 14, INK, true);
            card.addView(name);
            TextView details = label(format.format(new Date(file.lastModified())) + " · "
                    + Formatter.formatShortFileSize(this, file.length()), 13, MUTED, false);
            card.addView(details);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            Button view = button(getString(R.string.log_view), null, () -> showLog(file));
            Button share = button(getString(R.string.log_share), null, () -> shareLog(file));
            Button save = button(getString(R.string.log_save), null, () -> saveLog(file));
            LinearLayout.LayoutParams third = new LinearLayout.LayoutParams(0, -2, 1);
            third.setMargins(0, dp(6), dp(4), 0);
            row.addView(view, third);
            row.addView(share, new LinearLayout.LayoutParams(third));
            row.addView(save, new LinearLayout.LayoutParams(third));
            card.addView(row);
        }
    }

    private void showLog(File file) {
        String text;
        boolean truncated = file.length() > VIEW_LIMIT;
        try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
            long start = Math.max(0, file.length() - VIEW_LIMIT);
            byte[] data = new byte[(int) (file.length() - start)];
            in.seek(start);
            in.readFully(data);
            text = new String(data, StandardCharsets.UTF_8);
        } catch (Exception e) {
            text = e.toString();
        }
        TextView view = new TextView(this);
        view.setText(truncated ? getString(R.string.log_truncated) + "\n\n" + text : text);
        view.setTypeface(Typeface.MONOSPACE);
        view.setTextSize(11);
        view.setTextColor(INK);
        view.setTextIsSelectable(true);
        view.setPadding(dp(16), dp(12), dp(16), dp(12));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(view);
        new AlertDialog.Builder(this)
                .setTitle(file.getName())
                .setView(scroll)
                .setPositiveButton(R.string.close, null)
                .setNeutralButton(R.string.log_share, (d, w) -> shareLog(file))
                .show();
    }

    private Uri uriFor(File file) {
        return new Uri.Builder().scheme("content").authority(getPackageName() + LogProvider.AUTHORITY_SUFFIX)
                .appendPath(file.getName()).build();
    }

    private void shareLog(File file) {
        Uri uri = uriFor(file);
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_SUBJECT, file.getName())
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newRawUri(file.getName(), uri));
        DebugLog.i(TAG, "Sharing " + file.getName());
        startActivity(Intent.createChooser(send, getString(R.string.log_share)));
    }

    private void saveLog(File file) {
        pendingSave = file.getName();
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TITLE, file.getName());
        try {
            startActivityForResult(intent, SAVE_LOG);
        } catch (Exception e) {
            Toast.makeText(this, R.string.log_save_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != SAVE_LOG || resultCode != RESULT_OK || data == null || data.getData() == null || pendingSave == null) return;
        File source = new File(DebugLog.dir(this), pendingSave);
        boolean ok = false;
        try (InputStream in = new FileInputStream(source);
             OutputStream out = getContentResolver().openOutputStream(data.getData(), "w")) {
            if (out != null) {
                byte[] buffer = new byte[32 * 1024];
                int count;
                while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                ok = true;
            }
        } catch (Exception e) {
            DebugLog.e(TAG, "Saving log failed", e);
        }
        DebugLog.i(TAG, "Saved " + pendingSave + ": " + ok);
        Toast.makeText(this, ok ? R.string.log_saved : R.string.log_save_failed, Toast.LENGTH_SHORT).show();
        pendingSave = null;
    }

    private void confirmDeleteAll() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.log_delete_confirm)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    DebugLog.deleteAll(this);
                    fillList();
                    Toast.makeText(this, R.string.logs_deleted, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_PENDING, pendingSave);
    }
}
