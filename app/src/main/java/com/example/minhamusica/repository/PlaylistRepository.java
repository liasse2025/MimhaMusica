package com.example.minhamusica.repository;

import android.app.Application;
import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;
import androidx.lifecycle.LiveData;

import com.example.minhamusica.db.AppDatabase;
import com.example.minhamusica.db.PlaylistDao;
import com.example.minhamusica.db.PlaylistEntity;
import com.example.minhamusica.db.PlaylistSongCrossRef;
import com.example.minhamusica.model.Song;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PlaylistRepository {

    private final PlaylistDao playlistDao;
    private final LiveData<List<PlaylistEntity>> allPlaylists;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Application application;

    public PlaylistRepository(Application application) {
        this.application = application;
        AppDatabase db = AppDatabase.getDatabase(application);
        this.playlistDao = db.playlistDao();
        this.allPlaylists = playlistDao.getAllPlaylists();
    }

    public interface SongsLoadCallback {
        void onSongsLoaded(List<Song> songs);
        void onError(String message);
    }

    public LiveData<List<PlaylistEntity>> getAllPlaylists() {
        return allPlaylists;
    }

    public void insert(PlaylistEntity playlist) {
        executor.execute(() -> playlistDao.insert(playlist));
    }

    public void delete(PlaylistEntity playlist) {
        executor.execute(() -> playlistDao.delete(playlist));
    }

    public void addSongToPlaylist(int playlistId, Song song) {
        PlaylistSongCrossRef crossRef = new PlaylistSongCrossRef(playlistId, song.getId());
        executor.execute(() -> playlistDao.insertPlaylistSongCrossRef(crossRef));
    }

    public void getSongsForPlaylist(int playlistId, final SongsLoadCallback callback) {
        executor.execute(() -> {
            List<String> songIds = playlistDao.getSongIdsForPlaylist(playlistId);

            if (songIds == null || songIds.isEmpty()) {
                postResult(callback, new ArrayList<>());
                return;
            }

            List<Song> songList = fetchSongsFromMediaStoreByIds(songIds);
            postResult(callback, songList);
        });
    }

    private List<Song> fetchSongsFromMediaStoreByIds(List<String> songIds) {
        List<Song> songList = new ArrayList<>();
        ContentResolver contentResolver = application.getContentResolver();

        Uri musicUri = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                ? MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                : MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;

        String[] projection = {
                MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.ALBUM_ID
        };

        String selection = MediaStore.Audio.Media._ID + " IN (" + makePlaceholders(songIds.size()) + ")";
        String[] selectionArgs = songIds.toArray(new String[0]);

        try (Cursor cursor = contentResolver.query(musicUri, projection, selection, selectionArgs, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                int titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                int artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
                int pathCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA);
                int albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID);

                do {
                    String id = cursor.getString(idCol);
                    String title = cursor.getString(titleCol);
                    String artist = cursor.getString(artistCol);
                    String path = cursor.getString(pathCol);
                    long albumId = cursor.getLong(albumIdCol);
                    Uri artUri = Uri.parse("content://media/external/audio/albumart/" + albumId);
                    songList.add(new Song(id, title, artist, path, artUri.toString()));
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            Log.e("PlaylistRepository", "Erro ao buscar músicas do MediaStore", e);
        }
        return songList;
    }

    private String makePlaceholders(int len) {
        if (len < 1) return "";
        StringBuilder sb = new StringBuilder(len * 2 - 1);
        sb.append("?");
        for (int i = 1; i < len; i++) sb.append(",?");
        return sb.toString();
    }

    private void postResult(final SongsLoadCallback callback, final List<Song> songs) {
        new Handler(Looper.getMainLooper()).post(() -> callback.onSongsLoaded(songs));
    }
}