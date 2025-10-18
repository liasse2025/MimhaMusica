package com.example.minhamusica.repository;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;

import com.example.minhamusica.model.Song;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MusicRepository {

    private static final String TAG = "MusicRepository";
    private final Context applicationContext;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public MusicRepository(Context context) {
        this.applicationContext = context.getApplicationContext();
    }

    public interface SongsLoadCallback {
        void onSongsLoaded(List<Song> songs);
        void onError(String message);
    }

    public void getAllLocalSongsAsync(final SongsLoadCallback callback) {
        executor.execute(() -> {
            List<Song> songList = new ArrayList<>();
            ContentResolver contentResolver = applicationContext.getContentResolver();

            Uri musicUri = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                    ? MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                    : MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;

            String[] projection = {
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.DATA, // Caminho do arquivo (path)
                    MediaStore.Audio.Media.ALBUM_ID
            };

            String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0";
            String sortOrder = MediaStore.Audio.Media.TITLE + " ASC";

            try (Cursor cursor = contentResolver.query(musicUri, projection, selection, null, sortOrder)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                    int titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                    int artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
                    int pathColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA);
                    int albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID);

                    do {
                        String id = cursor.getString(idColumn);
                        String title = cursor.getString(titleColumn);
                        String artist = cursor.getString(artistColumn);
                        String path = cursor.getString(pathColumn);
                        long albumId = cursor.getLong(albumIdColumn);

                        Uri albumArtUri = Uri.parse("content://media/external/audio/albumart/" + albumId);

                        // Usa o construtor correto do modelo Song
                        songList.add(new Song(id, title, artist, path, albumArtUri.toString()));

                    } while (cursor.moveToNext());
                }
            } catch (Exception e) {
                Log.e(TAG, "Erro ao buscar músicas.", e);
                postError(callback, "Falha ao carregar músicas.");
                return;
            }

            postResult(callback, songList);
        });
    }

    private void postResult(final SongsLoadCallback callback, final List<Song> songList) {
        new Handler(Looper.getMainLooper()).post(() -> callback.onSongsLoaded(songList));
    }

    private void postError(final SongsLoadCallback callback, final String message) {
        new Handler(Looper.getMainLooper()).post(() -> callback.onError(message));
    }
}