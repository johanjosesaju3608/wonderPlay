package com.wonderplay.upgrade;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import org.json.JSONObject;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

/** No app/Kotlin/AndroidX references: compatible with both minified release APKs. */
public final class UpgradeProbe extends Instrumentation {
    private String phase;
    @Override public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        phase = arguments.getString("phase", "verify");
        start();
    }
    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            checkFixture();
            result.putString("stream", "Upgrade fixture " + phase + " passed\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable error) {
            StringWriter trace = new StringWriter();
            error.printStackTrace(new PrintWriter(trace));
            result.putString("stream", trace.toString());
            finish(Activity.RESULT_CANCELED, result);
        }
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    private static int count(SQLiteDatabase db, String sql) {
        try (Cursor cursor = db.rawQuery(sql, null)) {
            require(cursor.moveToFirst(), "Missing result");
            return cursor.getInt(0);
        }
    }
    private static byte[] concat(byte[]... arrays) throws IOException {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        for (byte[] bytes : arrays) stream.write(bytes);
        return stream.toByteArray();
    }
    private static byte[] field(int tag, byte[] bytes) throws IOException {
        require(bytes.length < 128, "Fixture protobuf field too long");
        return concat(new byte[] {(byte) tag, (byte) bytes.length}, bytes);
    }
    private static byte[] pref(String key, byte[] value) throws IOException {
        return field(10, concat(field(10, key.getBytes("UTF-8")), field(18, value)));
    }
    private static byte[] stringValue(String value) throws IOException { return field(42, value.getBytes("UTF-8")); }
    private static byte[] read(File file) throws IOException {
        try (FileInputStream input = new FileInputStream(file); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096]; int length;
            while ((length = input.read(buffer)) != -1) output.write(buffer, 0, length);
            return output.toByteArray();
        }
    }
    private static void write(File file, byte[] bytes) throws IOException {
        file.getParentFile().mkdirs();
        try (FileOutputStream output = new FileOutputStream(file)) { output.write(bytes); }
    }
    private static String payload(String id, boolean local, File audio) throws Exception {
        JSONObject value = new JSONObject().put("id", id).put("title", local ? "Local upgrade fixture" : "Upgrade preservation fixture")
            .put("artist", "wonderPlay test").put("durationMs", 1000).put("source", local ? "local" : "archive").put("sourceId", "upgrade-fixture");
        if (local) value.put("streamUrl", audio.toURI().toString());
        return value.toString();
    }
    private void checkFixture() throws Exception {
        Context context = getTargetContext();
        File audio = new File(context.getFilesDir(), "downloads/upgrade-fixture.audio");
        File preferences = new File(context.getFilesDir(), "datastore/wonderplay_preferences.preferences_pb");
        byte[] savedPreferences = concat(pref("theme", stringValue("LIGHT")), pref("audio_quality", stringValue("LOW")),
            pref("reduced_motion", new byte[] {8, 1}), pref("wifi_only", new byte[] {8, 1}), pref("autoplay", new byte[] {8, 0}),
            pref("recent_searches", stringValue("[\"upgrade fixture search\"]")));
        ByteBuffer wav = ByteBuffer.allocate(88244).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes("US-ASCII")).putInt(88236).put("WAVEfmt ".getBytes("US-ASCII")).putInt(16)
            .putShort((short) 1).putShort((short) 1).putInt(44100).putInt(88200).putShort((short) 2).putShort((short) 16)
            .put("data".getBytes("US-ASCII")).putInt(88200);
        String id = "archive:upgrade-fixture";
        try (SQLiteDatabase library = SQLiteDatabase.openDatabase(context.getDatabasePath("wonderplay.db").getPath(), null, SQLiteDatabase.OPEN_READWRITE);
             SQLiteDatabase downloads = SQLiteDatabase.openDatabase(context.getDatabasePath("wonderplay-downloads.db").getPath(), null, SQLiteDatabase.OPEN_READWRITE)) {
            if (phase.equals("seed")) {
                library.execSQL("INSERT OR REPLACE INTO tracks(id,payload) VALUES (?,?)", new Object[] {id, payload(id, false, audio)});
                library.execSQL("INSERT OR REPLACE INTO favorites(trackId,addedAt) VALUES (?,1)", new Object[] {id});
                library.execSQL("INSERT OR REPLACE INTO history(trackId,playedAt) VALUES (?,1)", new Object[] {id});
                library.execSQL("INSERT OR REPLACE INTO playlists(id,name,createdAt) VALUES (987654,'Upgrade keeps my music',1)");
                library.execSQL("INSERT OR REPLACE INTO playlist_tracks(playlistId,trackId,position) VALUES (987654,?,0)", new Object[] {id});
                library.execSQL("INSERT OR REPLACE INTO tracks(id,payload) VALUES ('local:upgrade-fixture',?)", new Object[] {payload("local:upgrade-fixture", true, audio)});
                library.execSQL("INSERT OR REPLACE INTO local_tracks(trackId,addedAt) VALUES ('local:upgrade-fixture',1)");
                library.execSQL("DELETE FROM queue_items");
                library.execSQL("INSERT INTO queue_items(position,payload) VALUES (0,?)", new Object[] {payload(id, false, audio)});
                library.execSQL("INSERT OR REPLACE INTO queue_state(id,trackIndex,positionMs) VALUES (0,0,250)");
                downloads.execSQL("INSERT OR REPLACE INTO downloads(id,payload,generation,status,bytes,total,file,artwork,license,page,error) VALUES (?,?,'upgrade-fixture','Ready',88244,88244,'upgrade-fixture.audio','','https://creativecommons.org/publicdomain/zero/1.0/','https://archive.org/','')", new Object[] {id, payload(id, false, audio)});
                write(audio, wav.array()); write(preferences, savedPreferences);
            } else {
                require(phase.equals("verify"), "Expected phase=seed or verify");
                require(count(library, "SELECT count(*) FROM favorites WHERE trackId='" + id + "'") == 1, "Favorite lost");
                require(count(library, "SELECT count(*) FROM history WHERE trackId='" + id + "'") == 1, "History lost");
                require(count(library, "SELECT count(*) FROM playlists WHERE id=987654 AND name='Upgrade keeps my music'") == 1, "Playlist lost");
                require(count(library, "SELECT count(*) FROM playlist_tracks WHERE playlistId=987654 AND trackId='" + id + "'") == 1, "Playlist entry lost");
                require(count(library, "SELECT count(*) FROM local_tracks WHERE trackId='local:upgrade-fixture'") == 1, "Local track lost");
                require(count(library, "SELECT count(*) FROM queue_items WHERE payload LIKE '%upgrade-fixture%'") == 1, "Queue lost");
                require(count(library, "SELECT count(*) FROM queue_state WHERE id=0 AND trackIndex=0 AND positionMs=250") == 1, "Queue position lost");
                require(count(downloads, "SELECT count(*) FROM downloads WHERE id='" + id + "' AND status='Ready'") == 1, "Download record lost");
                require(Arrays.equals(wav.array(), read(audio)), "Downloaded audio bytes changed");
                require(Arrays.equals(savedPreferences, read(preferences)), "Settings or searches changed");
            }
        }
    }
}
