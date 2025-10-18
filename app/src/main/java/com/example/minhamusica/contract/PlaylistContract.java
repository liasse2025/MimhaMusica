package com.example.minhamusica.contract;

import com.example.minhamusica.db.PlaylistEntity;
import com.example.minhamusica.model.Song;
import java.util.List;

public interface PlaylistContract {

    interface View {
        // Exibe a lista de playlists na RecyclerView
        void displayPlaylists(List<PlaylistEntity> playlists);

        // Exibe um diálogo para criar/renomear uma playlist
        void showCreatePlaylistDialog();

        // Exibe o conteúdo de uma playlist específica (lista de músicas)
        void openPlaylistContent(PlaylistEntity playlist, List<Song> songs);

        // Mostra mensagens de sucesso ou erro
        void showMessage(String message);
        void showErrorMessage(String message);
    }

    interface Presenter {
        // Inicializa a observação das playlists
        void loadPlaylists();

        // Chamado para criar uma nova playlist
        void createNewPlaylist(String name);

        // Chamado quando o usuário clica em uma playlist
        void playlistClicked(PlaylistEntity playlist);

        // Chamado para remover uma playlist
        void deletePlaylist(PlaylistEntity playlist);

        // Limpa recursos (se necessário)
        void destroy();
    }
}