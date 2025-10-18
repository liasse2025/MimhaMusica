package com.example.minhamusica.presenter;

import android.app.Application;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import com.example.minhamusica.contract.MusicPlayerContract;
import com.example.minhamusica.db.PlaylistEntity;
import com.example.minhamusica.model.Song;
import com.example.minhamusica.repository.MusicRepository;
import com.example.minhamusica.repository.PlaylistRepository;
import com.example.minhamusica.service.MusicService;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MusicPlayerPresenter implements
        MusicPlayerContract.Presenter,
        MusicService.OnPlaybackUpdateListener {

    private final MusicPlayerContract.View view;
    private final MusicRepository musicRepository;
    private final PlaylistRepository playlistRepository;
    private final Context context;

    private List<Song> masterSongList; // Lista original com todas as músicas
    private List<Song> currentlyDisplayedList; // Lista que está sendo exibida (pode ser a filtrada)
    private MusicService musicService;
    private boolean isBound = false;

    private boolean isShuffleOn = false;
    private boolean isRepeatOn = false;

    private final LiveData<List<PlaylistEntity>> allPlaylistsLiveData;
    private final Observer<List<PlaylistEntity>> playlistObserver;
    private final Random random = new Random();

    private final ServiceConnection musicConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            MusicService.MusicBinder binder = (MusicService.MusicBinder) service;
            musicService = binder.getService();
            musicService.setListener(MusicPlayerPresenter.this);
            isBound = true;

            musicRepository.getAllLocalSongsAsync(new MusicRepository.SongsLoadCallback() {
                @Override
                public void onSongsLoaded(List<Song> songs) {
                    masterSongList = new ArrayList<>(songs);
                    currentlyDisplayedList = new ArrayList<>(songs);

                    if (masterSongList != null && !masterSongList.isEmpty()) {
                        musicService.setSongList(masterSongList);
                        view.displaySongs(masterSongList);
                    } else {
                        view.showErrorMessage("Nenhuma música local foi encontrada.");
                    }
                }

                @Override
                public void onError(String message) {
                    view.showErrorMessage(message);
                }
            });

            view.setShuffleState(isShuffleOn);
            view.setRepeatState(isRepeatOn);
            allPlaylistsLiveData.observeForever(playlistObserver);
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isBound = false;
        }
    };

    public MusicPlayerPresenter(MusicPlayerContract.View view, Context context) {
        this.view = view;
        this.context = context;

        this.musicRepository = new MusicRepository(context);
        this.playlistRepository = new PlaylistRepository((Application) context.getApplicationContext());

        this.allPlaylistsLiveData = playlistRepository.getAllPlaylists();
        this.playlistObserver = playlists -> {};

        Intent playIntent = new Intent(context, MusicService.class);
        context.startService(playIntent);
        context.bindService(playIntent, musicConnection, Context.BIND_AUTO_CREATE);
    }

    @Override
    public void loadSongs() {
        if (isBound && masterSongList != null) {
            view.displaySongs(masterSongList);
        }
    }

    // --- IMPLEMENTAÇÃO DA BUSCA ---
    @Override
    public void searchSongs(String query) {
        if (masterSongList == null) return;

        if (query == null || query.trim().isEmpty()) {
            currentlyDisplayedList = new ArrayList<>(masterSongList);
            view.displaySongs(masterSongList);
            return;
        }

        List<Song> filteredList = new ArrayList<>();
        String lowerCaseQuery = query.toLowerCase();

        for (Song song : masterSongList) {
            if (song.getTitle().toLowerCase().contains(lowerCaseQuery) ||
                    song.getArtist().toLowerCase().contains(lowerCaseQuery)) {
                filteredList.add(song);
            }
        }
        currentlyDisplayedList = filteredList;
        view.displaySongs(filteredList);
    }

    @Override
    public void pausePlayback() {
        if (isBound && musicService.isPlaying()) {
            musicService.pausePlayback();
            // O updatePlaybackStatus na Activity será chamado via callback do Service,
            // atualizando o ícone de Play/Pause.
        }
    }

    @Override
    public void songClicked(Song song) {
        if (isBound && masterSongList != null) {
            // Usa a lista mestre para definir a fila de reprodução, não a lista filtrada
            musicService.setSongList(masterSongList);
            int newIndex = masterSongList.indexOf(song);
            if (newIndex != -1) {
                musicService.playSong(song, newIndex);
            }
        }
    }

    @Override
    public void playPauseClicked() {
        if (!isBound) return;

        if (musicService.isPlaying()) {
            musicService.pausePlayback();
        } else {
            if (musicService.getCurrentSongIndex() == -1 && masterSongList != null && !masterSongList.isEmpty()) {
                musicService.playSong(masterSongList.get(0), 0);
            } else {
                musicService.resumePlayback();
            }
        }
    }

    @Override
    public void nextClicked() {
        if (!isBound || masterSongList == null || masterSongList.isEmpty()) return;

        int currentIndex = musicService.getCurrentSongIndex();
        int nextIndex;

        if (isShuffleOn) {
            nextIndex = random.nextInt(masterSongList.size());
            if (nextIndex == currentIndex && masterSongList.size() > 1) {
                nextIndex = (currentIndex + 1) % masterSongList.size();
            }
        } else {
            nextIndex = (currentIndex + 1) % masterSongList.size();
        }
        musicService.playSong(masterSongList.get(nextIndex), nextIndex);
    }

    @Override
    public void previousClicked() {
        if (!isBound || masterSongList == null || masterSongList.isEmpty()) return;

        int currentIndex = musicService.getCurrentSongIndex();
        int prevIndex;

        if (isShuffleOn) {
            prevIndex = random.nextInt(masterSongList.size());
        } else {
            prevIndex = (currentIndex - 1 + masterSongList.size()) % masterSongList.size();
        }
        musicService.playSong(masterSongList.get(prevIndex), prevIndex);
    }

    // ... O resto dos métodos (seekTo, shuffleClicked, etc.) continua o mesmo
    @Override
    public void seekTo(int position) {
        if (isBound) musicService.seekTo(position);
    }

    @Override
    public void shuffleClicked() {
        isShuffleOn = !isShuffleOn;
        view.setShuffleState(isShuffleOn);
    }

    @Override
    public void repeatClicked() {
        isRepeatOn = !isRepeatOn;
        view.setRepeatState(isRepeatOn);
        if (isBound) musicService.setIsRepeatOne(isRepeatOn);
    }

    @Override
    public void playlistButtonClicked() {
        view.openPlaylistManagement();
    }

    @Override
    public void addToPlaylistClicked(Song song) {
        List<PlaylistEntity> currentPlaylists = allPlaylistsLiveData.getValue();
        if (currentPlaylists == null || currentPlaylists.isEmpty()) {
            view.showErrorMessage("Crie uma playlist primeiro.");
            return;
        }
        view.showAddToPlaylistDialog(song, currentPlaylists);
    }

    @Override
    public void addSongToExistingPlaylist(int playlistId, Song song) {
        playlistRepository.addSongToPlaylist(playlistId, song);
        view.showSuccessMessage("Música adicionada à playlist.");
    }

    @Override
    public void destroy() {
        if (isBound) {
            context.unbindService(musicConnection);
            isBound = false;
        }
        allPlaylistsLiveData.removeObserver(playlistObserver);
    }

    // --- Callbacks do Service ---
    @Override
    public void onProgressUpdate(int currentPosition, int totalDuration) {
        view.updateSeekBar(currentPosition, totalDuration);
    }

    @Override
    public void onPlaybackStatusChanged(boolean isPlaying) {
        view.updatePlaybackStatus(isPlaying);
    }

    @Override
    public void onSongChanged(Song song) {
        view.updateSongInfo(song);
    }

    @Override
    public void showErrorMessage(String message) {
        view.showErrorMessage(message);
    }
}