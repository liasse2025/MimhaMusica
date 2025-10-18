package com.example.minhamusica.view;

import android.animation.ObjectAnimator;
import android.app.ActivityOptions;
import android.view.animation.LinearInterpolator;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

// Imports para a integração do ACRCloud e o delegado
import com.example.minhamusica.util.AcrCloudDelegate;
import com.acrcloud.rec.ACRCloudResult;
// Fim dos imports de integração

import com.example.minhamusica.R;
import com.example.minhamusica.contract.MusicPlayerContract;
import com.example.minhamusica.db.PlaylistEntity;
import com.example.minhamusica.model.Song;
import com.example.minhamusica.presenter.MusicPlayerPresenter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity implements MusicPlayerContract.View {

    private MusicPlayerContract.Presenter presenter;
    private SongsAdapter songsAdapter;
    private RecyclerView rvSongs;

    private ImageView ivAlbumArt;
    private TextView tvSongTitle, tvArtist, tvCurrentTime, tvTotalDuration;
    private ImageButton btnShuffle, btnPrevious, btnPlayPause, btnNext, btnRepeat, btnPlaylist;
    private SeekBar seekBar;
    private ObjectAnimator albumArtAnimator;

    // --- VARIÁVEIS ACRCLOUD ---
    private AcrCloudDelegate acrCloudDelegate;
    private AlertDialog loadingDialog;

    // Launcher para solicitar a permissão de gravação de áudio em tempo de execução
    private final ActivityResultLauncher<String> requestMicPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    // Se concedida, inicia o reconhecimento no delegado
                    if (acrCloudDelegate != null) {
                        // Garante que a reprodução local pare antes de gravar
                        presenter.pausePlayback();
                        acrCloudDelegate.startRecognize();
                    } else {
                        // Se acrCloudDelegate for nulo (não inicializado)
                        showErrorMessage("Serviço de Reconhecimento não está pronto.");
                    }
                } else {
                    showErrorMessage("Permissão de Microfone negada. Não é possível identificar a música.");
                }
            });
    // --- FIM VARIÁVEIS ACRCLOUD ---

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Minha Música"); // Título opcional
        }

        requestStoragePermission();
    }

    private void initializeApp() {
        presenter = new MusicPlayerPresenter(this, this);

        // --- INICIALIZAÇÃO DO ACRCLOUD DELEGATE (DEVE OCORRER APÓS PERMISSÕES DE STORAGE) ---
        acrCloudDelegate = new AcrCloudDelegate(this, new AcrCloudDelegate.RecognitionCallback() {
            @Override
            public void onRecognitionSuccess(String title, String artist) {
                dismissLoadingDialog();
                // A mensagem de sucesso não virá mais do ACRCloudDelegate (código 0),
                // mas sim da lógica corrigida de parsing
                showSuccessMessage("Música identificada: " + title + " por " + artist);
                updateRecognizedSongInfo(title, artist); // Atualiza UI e pausa a reprodução local
            }

            @Override
            public void onRecognitionFailed(String error) {
                dismissLoadingDialog();
                showErrorMessage("Falha na Identificação: " + error);
            }

            @Override
            public void showLoading(boolean isLoading) {
                // A UI deve ser manipulada na thread principal, que já está sendo feito por este callback
                if (isLoading) showLoadingDialog();
                else dismissLoadingDialog();
            }
        });

        // Inicializa o ACRCloud Client.
        if (!acrCloudDelegate.init()) {
            showErrorMessage("Erro na inicialização da API de Reconhecimento.");
        }
        // --- FIM INICIALIZAÇÃO ACRCLOUD ---

        setupUI();
        setupRecyclerView();
        setupAlbumArtAnimator();
        presenter.loadSongs();
    }

    private void setupUI() {
        rvSongs = findViewById(R.id.rvSongs);
        ivAlbumArt = findViewById(R.id.ivAlbumArt);
        tvSongTitle = findViewById(R.id.tvSongTitle);
        tvArtist = findViewById(R.id.tvArtist);
        tvCurrentTime = findViewById(R.id.tvCurrentTime);
        tvTotalDuration = findViewById(R.id.tvTotalDuration);
        btnShuffle = findViewById(R.id.btnShuffle);
        btnPrevious = findViewById(R.id.btnPrevious);
        btnPlayPause = findViewById(R.id.btnPlayPause);
        btnNext = findViewById(R.id.btnNext);
        btnRepeat = findViewById(R.id.btnRepeat);
        btnPlaylist = findViewById(R.id.btnPlaylist);

        btnPlaylist.setOnClickListener(v -> presenter.playlistButtonClicked());
        btnPlayPause.setOnClickListener(v -> presenter.playPauseClicked());
        btnNext.setOnClickListener(v -> presenter.nextClicked());
        btnPrevious.setOnClickListener(v -> presenter.previousClicked());
        btnShuffle.setOnClickListener(v -> presenter.shuffleClicked());
        btnRepeat.setOnClickListener(v -> presenter.repeatClicked());

        seekBar = findViewById(R.id.seekBar);
        if (seekBar != null) {
            seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (fromUser) presenter.seekTo(progress);
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });
        } else {
            showErrorMessage("ERRO DE LAYOUT: SeekBar não encontrada.");
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        MenuItem searchItem = menu.findItem(R.id.action_search);
        // O item do ACRCloud será 'action_recognize' no menu.

        SearchView searchView = (SearchView) searchItem.getActionView();
        searchView.setQueryHint("Buscar por título ou artista...");

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) { return false; }

            @Override
            public boolean onQueryTextChange(String newText) {
                presenter.searchSongs(newText);
                return true;
            }
        });

        searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
            @Override
            public boolean onMenuItemActionExpand(MenuItem item) { return true; }

            @Override
            public boolean onMenuItemActionCollapse(MenuItem item) {
                presenter.searchSongs("");
                return true;
            }
        });

        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_recognize) {
            recognizeMusicClicked();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // --- MÉTODOS ACRCLOUD ---

    private void recognizeMusicClicked() {
        // Verifica a permissão do microfone antes de começar a gravar
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            if (acrCloudDelegate != null) {
                // Se concedida, inicia o reconhecimento (e pausa a reprodução local via callback de MicPermission)
                presenter.pausePlayback();
                acrCloudDelegate.startRecognize();
            } else {
                showErrorMessage("Serviço de Reconhecimento não está pronto.");
            }
        } else {
            // Solicita a permissão e o resultado será tratado pelo requestMicPermissionLauncher
            requestMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void showLoadingDialog() {
        if (loadingDialog == null) {
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setMessage("Identificando música... Por favor, espere.");
            builder.setCancelable(false);
            loadingDialog = builder.create();
        }
        if (!loadingDialog.isShowing()) {
            loadingDialog.show();
        }
    }

    private void dismissLoadingDialog() {
        if (loadingDialog != null && loadingDialog.isShowing()) {
            loadingDialog.dismiss();
        }
    }

    private void updateRecognizedSongInfo(String title, String artist) {
        // Atualiza a UI com a música reconhecida
        tvSongTitle.setText(title);
        tvArtist.setText(artist);

        // A pausa na reprodução é feita no início do recognizeMusicClicked ou no MicPermissionLauncher
    }

    // --- FIM MÉTODOS ACRCLOUD ---

    private void setupAlbumArtAnimator() {
        if (ivAlbumArt != null) {
            albumArtAnimator = ObjectAnimator.ofFloat(ivAlbumArt, "rotation", 0f, 360f);
            albumArtAnimator.setDuration(20000);
            albumArtAnimator.setRepeatCount(ObjectAnimator.INFINITE);
            albumArtAnimator.setRepeatMode(ObjectAnimator.RESTART);
            albumArtAnimator.setInterpolator(new LinearInterpolator());
        }
    }

    private void setupRecyclerView() {
        songsAdapter = new SongsAdapter(new ArrayList<>(), this::onSongClick, this::onSongMenuClick);
        rvSongs.setLayoutManager(new LinearLayoutManager(this));
        rvSongs.setAdapter(songsAdapter);
    }

    private void onSongClick(Song song) {
        presenter.songClicked(song);
    }

    private void onSongMenuClick(Song song) {
        final CharSequence[] options = {"Adicionar à Playlist", "Detalhes da Música"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Opções para '" + song.getTitle() + "'");
        builder.setItems(options, (dialog, item) -> {
            if (options[item].equals("Adicionar à Playlist")) {
                presenter.addToPlaylistClicked(song);
            } else if (options[item].equals("Detalhes da Música")) {
                showSongDetailsDialog(song);
            }
        });
        builder.show();
    }

    private void showSongDetailsDialog(Song song) {
        StringBuilder details = new StringBuilder();
        details.append("Título: ").append(song.getTitle()).append("\n\n");
        details.append("Artista: ").append(song.getArtist()).append("\n\n");
        details.append("Caminho: ").append(song.getPath());

        new AlertDialog.Builder(this)
                .setTitle("Detalhes da Música")
                .setMessage(details.toString())
                .setPositiveButton("OK", (dialog, which) -> dialog.dismiss())
                .show();
    }

    @Override
    public void displaySongs(List<Song> songs) {
        songsAdapter.updateSongs(songs);
    }

    @Override
    public void updateSongInfo(Song song) {
        tvSongTitle.setText(song.getTitle());
        tvArtist.setText(song.getArtist());
    }

    @Override
    public void updatePlaybackStatus(boolean isPlaying) {
        btnPlayPause.setImageResource(isPlaying ? R.drawable.ic_pause : R.drawable.play_arrow);
        if (albumArtAnimator != null) {
            if (isPlaying) {
                if (albumArtAnimator.isPaused()) albumArtAnimator.resume();
                else albumArtAnimator.start();
            } else {
                albumArtAnimator.pause();
            }
        }
    }

    @Override
    public void updateSeekBar(int currentPosition, int totalDuration) {
        if (seekBar != null) {
            seekBar.setMax(totalDuration);
            seekBar.setProgress(currentPosition);
        }
        tvCurrentTime.setText(formatDuration(currentPosition));
        tvTotalDuration.setText(formatDuration(totalDuration));
    }

    @Override
    public void setShuffleState(boolean isOn) {
        btnShuffle.setImageTintList(ContextCompat.getColorStateList(this, isOn ? R.color.colorAccent : R.color.text_secondary));
    }

    @Override
    public void setRepeatState(boolean isOn) {
        btnRepeat.setImageTintList(ContextCompat.getColorStateList(this, isOn ? R.color.colorAccent : R.color.text_secondary));
    }

    @Override
    public void openPlaylistManagement() {
        Intent intent = new Intent(this, PlaylistActivity.class);
        Bundle options = ActivityOptions.makeSceneTransitionAnimation(this).toBundle();
        startActivity(intent, options);
    }

    @Override
    public void showAddToPlaylistDialog(Song song, List<PlaylistEntity> playlists) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Adicionar à Playlist");
        List<String> playlistNames = new ArrayList<>();
        for (PlaylistEntity p : playlists) playlistNames.add(p.getName());

        builder.setItems(playlistNames.toArray(new String[0]), (dialog, which) -> {
            presenter.addSongToExistingPlaylist(playlists.get(which).getId(), song);
        });
        builder.show();
    }

    @Override
    public void showSuccessMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void showErrorMessage(String message) {
        Toast.makeText(this, "ERRO: " + message, Toast.LENGTH_LONG).show();
    }

    private String formatDuration(long millis) {
        return String.format(Locale.getDefault(), "%d:%02d",
                TimeUnit.MILLISECONDS.toMinutes(millis),
                TimeUnit.MILLISECONDS.toSeconds(millis) -
                        TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(millis))
        );
    }

    // Corrigido para garantir que o ACRCloud só seja inicializado APÓS a permissão de Storage
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) initializeApp();
                else showErrorMessage("Permissão negada. O aplicativo não pode carregar as músicas.");
            });

    private void requestStoragePermission() {
        String permission = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            initializeApp();
        } else {
            requestPermissionLauncher.launch(permission);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (presenter != null) presenter.destroy();
        // LIBERA OS RECURSOS DO ACRCLOUD
        if (acrCloudDelegate != null) acrCloudDelegate.release();
    }
}
