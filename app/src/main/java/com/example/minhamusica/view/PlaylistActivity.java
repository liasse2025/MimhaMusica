package com.example.minhamusica.view;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.minhamusica.R;
import com.example.minhamusica.contract.PlaylistContract;
import com.example.minhamusica.db.PlaylistEntity;
import com.example.minhamusica.model.Song;
import com.example.minhamusica.presenter.PlaylistPresenter;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import java.util.ArrayList;
import java.util.List;

public class PlaylistActivity extends AppCompatActivity implements PlaylistContract.View {

    private PlaylistContract.Presenter presenter;
    private RecyclerView rvPlaylists;
    private PlaylistAdapter playlistAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setEnterTransition(new android.transition.Fade());
        getWindow().setExitTransition(new android.transition.Fade());
        setContentView(R.layout.activity_playlist);

        Toolbar toolbar = findViewById(R.id.toolbar_playlist);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Minhas Playlists");
        }

        // 1. Cria o Presenter, dando a ele uma referência a esta View e ao Application
        presenter = new PlaylistPresenter(this, getApplication());

        rvPlaylists = findViewById(R.id.rv_playlists);
        setupRecyclerView();

        FloatingActionButton fabAddPlaylist = findViewById(R.id.fab_add_playlist);
        fabAddPlaylist.setOnClickListener(v -> showCreatePlaylistDialog());

        // 2. Pede ao Presenter para carregar os dados
        presenter.loadPlaylists();
    }

    private void setupRecyclerView() {
        playlistAdapter = new PlaylistAdapter(new ArrayList<>(), this::onPlaylistClick, this::onPlaylistMenuClick);
        rvPlaylists.setLayoutManager(new LinearLayoutManager(this));
        rvPlaylists.setAdapter(playlistAdapter);
    }

    // --- Métodos de Callback (Ações do Usuário) ---

    private void onPlaylistClick(PlaylistEntity playlist) {
        // Apenas informa o Presenter que uma playlist foi clicada
        presenter.playlistClicked(playlist);
    }

    private void onPlaylistMenuClick(PlaylistEntity playlist) {
        // Mostra o menu de contexto com a opção de deletar
        showPlaylistContextMenu(playlist);
    }

    private void showPlaylistContextMenu(PlaylistEntity playlist) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Opções para " + playlist.getName());
        String[] options = {"Excluir Playlist"};

        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                // Informa o Presenter que o usuário quer deletar
                presenter.deletePlaylist(playlist);
            }
        });
        builder.show();
    }

    // --- Implementação dos Métodos da View (Comandos do Presenter) ---

    @Override
    public void displayPlaylists(List<PlaylistEntity> playlists) {
        // Atualiza o adapter com a nova lista vinda do Presenter
        playlistAdapter.updatePlaylists(playlists);
    }

    @Override
    public void showCreatePlaylistDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Nome da Nova Playlist");

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        builder.setView(input);

        builder.setPositiveButton("Criar", (dialog, which) -> {
            String playlistName = input.getText().toString().trim();
            // Informa o Presenter para criar uma nova playlist com o nome digitado
            presenter.createNewPlaylist(playlistName);
        });
        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    @Override
    public void openPlaylistContent(PlaylistEntity playlist, List<Song> songs) {
        // Ação para abrir a tela de detalhes da playlist (atualmente mostra um Toast)
        String message = songs.isEmpty() ? "Playlist vazia." : songs.size() + " músicas.";
        Toast.makeText(this, "Abrindo " + playlist.getName() + ": " + message, Toast.LENGTH_LONG).show();
        // Futuramente, você iniciaria uma nova Activity aqui, passando a lista de músicas.
    }

    @Override
    public void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void showErrorMessage(String message) {
        Toast.makeText(this, "ERRO: " + message, Toast.LENGTH_LONG).show();
    }

    // --- Métodos de Ciclo de Vida ---

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Informa o Presenter para limpar seus recursos
        presenter.destroy();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed(); // Lida com o clique na seta de "voltar"
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}