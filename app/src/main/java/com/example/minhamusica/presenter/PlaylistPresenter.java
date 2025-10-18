package com.example.minhamusica.presenter;

import android.app.Application;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import com.example.minhamusica.contract.PlaylistContract;
import com.example.minhamusica.db.PlaylistEntity;
import com.example.minhamusica.model.Song;
import com.example.minhamusica.repository.PlaylistRepository;
import com.example.minhamusica.service.MusicService;

import java.util.List;

public class PlaylistPresenter implements PlaylistContract.Presenter {

    private final PlaylistContract.View view;
    private final PlaylistRepository playlistRepository;
    private final LiveData<List<PlaylistEntity>> allPlaylistsLiveData;
    private final Observer<List<PlaylistEntity>> playlistObserver;
    private MusicService musicService;
    private boolean isBound = false;


    public PlaylistPresenter(PlaylistContract.View view, Application application) {
        this.view = view;
        this.playlistRepository = new PlaylistRepository(application);

        // Pega o LiveData do repositório
        allPlaylistsLiveData = playlistRepository.getAllPlaylists();

        // Cria um observador que será notificado sempre que a lista de playlists mudar no banco de dados
        playlistObserver = playlists -> {
            // Quando a lista muda, manda a View se atualizar
            view.displayPlaylists(playlists);
        };
    }

    @Override
    public void loadPlaylists() {
        // Começa a observar as mudanças na lista de playlists para sempre (até o destroy)
        allPlaylistsLiveData.observeForever(playlistObserver);
    }

    @Override
    public void createNewPlaylist(String name) {
        if (name == null || name.trim().isEmpty()) {
            view.showErrorMessage("O nome da playlist não pode ser vazio.");
            return;
        }

        PlaylistEntity newPlaylist = new PlaylistEntity(name.trim());
        playlistRepository.insert(newPlaylist); // Pede para o repositório salvar

        // O LiveData vai notificar a View automaticamente sobre a nova playlist.
        view.showMessage("Playlist '" + name + "' criada!");
    }



    @Override
    public void playlistClicked(PlaylistEntity playlist) {
        // Pede ao repositório para buscar as músicas desta playlist
        playlistRepository.getSongsForPlaylist(playlist.getId(), new PlaylistRepository.SongsLoadCallback() {
            @Override
            public void onSongsLoaded(List<Song> songs) {
                // Quando as músicas chegarem, manda a View abrir a tela de conteúdo
                view.openPlaylistContent(playlist, songs);
            }

            @Override
            public void onError(String message) {
                view.showErrorMessage(message);
            }
        });
    }

    @Override
    public void deletePlaylist(PlaylistEntity playlist) {
        playlistRepository.delete(playlist); // Pede para o repositório deletar
        view.showMessage("Playlist '" + playlist.getName() + "' excluída.");
    }

    @Override
    public void destroy() {
        // ESSENCIAL: Para de observar para evitar vazamentos de memória
        allPlaylistsLiveData.removeObserver(playlistObserver);
    }
}