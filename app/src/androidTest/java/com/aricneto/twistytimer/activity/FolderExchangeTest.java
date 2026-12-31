package com.aricneto.twistytimer.activity;

import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.ContextWrapper;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.aricneto.twistytimer.TwistyTimer;
import com.aricneto.twistytimer.database.PracticeExchange;
import com.aricneto.twistytimer.utils.Prefs;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.File;
import java.io.FileNotFoundException;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class FolderExchangeTest {
    static final Uri TREE = DocumentsContract.buildTreeDocumentUri("test.ticky", "folder");

    /** Exercise the platform DocumentsContract resolver, using an isolated local provider. */
    static final class Folder extends ContentProvider {
        private final File directory;
        Folder(File directory) { this.directory = directory; }

        @Override public boolean onCreate() { return true; }
        @Override public Cursor query(Uri uri, String[] columns, String where, String[] args, String order) {
            MatrixCursor cursor = new MatrixCursor(columns);
            for (String file : directory.list()) cursor.addRow(new String[]{file,file});
            return cursor;
        }
        @Override public Bundle call(String method, String arg, Bundle extras) {
            if (!"android:createDocument".equals(method)) throw new UnsupportedOperationException(method);
            String name = extras.getString(DocumentsContract.Document.COLUMN_DISPLAY_NAME);
            Bundle result = new Bundle();
            result.putParcelable("uri", DocumentsContract.buildDocumentUriUsingTree(TREE, name));
            return result;
        }
        @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
            return ParcelFileDescriptor.open(new File(directory, DocumentsContract.getDocumentId(uri)),
                    ParcelFileDescriptor.parseMode(mode));
        }
        @Override public String getType(Uri uri) { return "application/json"; }
        @Override public int delete(Uri uri, String q, String[] args) { throw new UnsupportedOperationException(); }
        @Override public int update(Uri uri, ContentValues data, String q, String[] args) { throw new UnsupportedOperationException(); }
        @Override public Uri insert(Uri uri, ContentValues data) { throw new UnsupportedOperationException(); }
    }

    @Test public void twoDevicesSyncWithoutDuplication() throws Exception {
        org.junit.Assume.assumeTrue(android.os.Build.VERSION.SDK_INT >= 29);
        var prefs = Prefs.getPrefs();
        var saved = prefs.getAll();
        var db = TwistyTimer.getDBHandler().getWritableDatabase();
        File folder = new File(TwistyTimer.getAppContext().getCacheDir(), java.util.UUID.randomUUID().toString());
        assertTrue(folder.mkdir());
        Folder provider = new Folder(folder);
        var info = new android.content.pm.ProviderInfo();
        info.authority = TREE.getAuthority();
        provider.attachInfo(TwistyTimer.getAppContext(), info);
        var resolver = ContentResolver.wrap(provider);
        var context = new ContextWrapper(TwistyTimer.getAppContext()) {
            @Override public ContentResolver getContentResolver() { return resolver; }
        };
        String a = java.util.UUID.randomUUID().toString();
        String b = java.util.UUID.randomUUID().toString();
        db.beginTransaction();
        try {
            prefs.edit().putString("practiceFolder", TREE.toString()).putString("practiceDevice", a).apply();
            db.execSQL("INSERT INTO times(_id,type,subtype,time,date,scramble,penalty,comment,history)"
                    + " VALUES(-352,'333','test',11000,12545111,'F B',0,'transfer test',0)");
            assertEquals(0,PracticeExchange.sync(context));
            assertEquals(1,folder.list().length);
            db.execSQL("DELETE FROM times WHERE _id=-352");
            prefs.edit().putString("practiceDevice",b).apply();
            assertEquals(1,PracticeExchange.sync(context));
            assertEquals(0,PracticeExchange.sync(context));
            try (var cursor = db.rawQuery("SELECT history,comment FROM times WHERE date=12545111",null)) {
                assertEquals(1,cursor.getCount());
                cursor.moveToFirst();
                assertEquals(1,cursor.getInt(0));
                assertEquals("transfer test",cursor.getString(1));
            }
            db.execSQL("UPDATE times SET comment='local edit', time=15000 WHERE date=12545111");
            prefs.edit().putString("practiceDevice",a).apply();
            assertEquals(0,PracticeExchange.sync(context));
            assertEquals(1,android.database.DatabaseUtils.queryNumEntries(db, "times",
                    "date=12545111 AND comment='local edit' AND time=15000", null));
            db.execSQL("DELETE FROM times WHERE date=12545111");
            prefs.edit().putString("practiceDevice",b).apply();
            assertEquals(0,PracticeExchange.sync(context));
            assertEquals(0,android.database.DatabaseUtils.queryNumEntries(db, "times", "date=12545111", null));
        } finally {
            db.endTransaction();
            var restore = prefs.edit();
            for (String key : new String[]{"practiceFolder","practiceDevice","lastPracticeSync"}) {
                if (saved.get(key) instanceof String text) restore.putString(key,text);
                else if (saved.get(key) instanceof Long n) restore.putLong(key,n);
                else restore.remove(key);
            }
            for (File file : folder.listFiles()) {
                restore.remove("merged." + file.getName());
                file.delete();
            }
            restore.commit();
            folder.delete();
        }
    }
}
