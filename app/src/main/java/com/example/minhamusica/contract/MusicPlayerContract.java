package com.example.minhamusica.contract;

import com.example.minhamusica.db.PlaylistEntity;
import com.example.minhamusica.model.Song;
import java.util.List;

public interface MusicPlayerContract {

    interface View {
        void displaySongs(List<Song> songs);
        void updateSongInfo(Song song);
        void updatePlaybackStatus(boolean isPlaying);
        void updateSeekBar(int currentPosition, int totalDuration);
        void showErrorMessage(String message);
        void setShuffleState(boolean isOn);
        void setRepeatState(boolean isOn);
        void openPlaylistManagement();
        void showAddToPlaylistDialog(Song song, List<PlaylistEntity> playlists);
        void showSuccessMessage(String message);
    }

    interface Presenter {
        void loadSongs();
        void songClicked(Song song);
        void playPauseClicked();
        void nextClicked();
        void previousClicked();
        void seekTo(int position);
        void shuffleClicked();
        void repeatClicked();
        void playlistButtonClicked();
        void addToPlaylistClicked(Song song);
        void addSongToExistingPlaylist(int playlistId, Song song);

        // --- MÉTODO DE BUSCA ADICIONADO ---
        void searchSongs(String query);
        void pausePlayback();

        void destroy();
    }
}