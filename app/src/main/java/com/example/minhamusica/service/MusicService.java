package com.example.minhamusica.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.support.v4.media.MediaMetadataCompat;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;
import android.util.Log;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.media.app.NotificationCompat.MediaStyle;
import com.example.minhamusica.R;
import com.example.minhamusica.model.Song;
import com.example.minhamusica.view.MainActivity;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class MusicService extends android.app.Service implements
        MediaPlayer.OnPreparedListener,
        MediaPlayer.OnCompletionListener,
        MediaPlayer.OnErrorListener {

    private static final String TAG = "MusicService";
    private static final int NOTIFICATION_ID = 101;
    private static final String CHANNEL_ID = "music_playback_channel";

    private final IBinder musicBinder = new MusicBinder();

    private MediaPlayer mediaPlayer;
    private List<Song> songList;
    private Song currentSong;
    private int currentSongIndex = -1;
    private boolean isRepeatOne = false;

    private MediaSessionCompat mediaSession;
    private OnPlaybackUpdateListener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable updateSeekBarRunnable;

    // --- INTERFACE DE COMUNICAÇÃO ---
    public interface OnPlaybackUpdateListener {
        void onProgressUpdate(int currentPosition, int totalDuration);
        void onPlaybackStatusChanged(boolean isPlaying);
        void onSongChanged(Song song);
        void showErrorMessage(String message);
    }

    public class MusicBinder extends Binder {
        public MusicService getService() {
            return MusicService.this;
        }
    }

    // --- MÉTODO QUE ESTAVA FALTANDO ---
    public void setListener(OnPlaybackUpdateListener listener) {
        this.listener = listener;
    }
    // ------------------------------------

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return musicBinder;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        initMediaPlayer();
        setupSeekBarUpdater();
        setupMediaSession();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            MediaButtonReceiver.handleIntent(mediaSession, intent);
        }
        return START_STICKY;
    }

    private void initMediaPlayer() {
        mediaPlayer = new MediaPlayer();
        mediaPlayer.setOnPreparedListener(this);
        mediaPlayer.setOnCompletionListener(this);
        mediaPlayer.setOnErrorListener(this);
    }

    private void setupMediaSession() {
        ComponentName mediaButtonReceiver = new ComponentName(getApplicationContext(), MediaButtonReceiver.class);
        mediaSession = new MediaSessionCompat(getApplicationContext(), TAG, mediaButtonReceiver, null);
        mediaSession.setCallback(new MediaSessionCallback());
        mediaSession.setActive(true);
    }

    // --- MÉTODOS DE CONTROLE PÚBLICOS (CHAMADOS PELO PRESENTER) ---

    public void setSongList(List<Song> songs) {
        this.songList = songs;
    }

    public void playSong(Song song, int index) {
        if (song == null) return;
        currentSong = song;
        currentSongIndex = index;
        mediaPlayer.reset();
        try {
            mediaPlayer.setDataSource(getApplicationContext(), Uri.parse(song.getPath()));
            mediaPlayer.prepareAsync();
            if (listener != null) listener.onSongChanged(currentSong);
        } catch (IOException e) {
            Log.e(TAG, "Erro ao carregar música", e);
            if (listener != null) listener.showErrorMessage("Não foi possível carregar a música.");
        }
    }

    public void pausePlayback() {
        if (mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
            updateMediaSessionState(PlaybackStateCompat.STATE_PAUSED);
        }
    }

    public void resumePlayback() {
        if (!mediaPlayer.isPlaying()) {
            mediaPlayer.start();
            updateMediaSessionState(PlaybackStateCompat.STATE_PLAYING);
        }
    }

    public void seekTo(int position) {
        mediaPlayer.seekTo(position);
        updateMediaSessionState(isPlaying() ? PlaybackStateCompat.STATE_PLAYING : PlaybackStateCompat.STATE_PAUSED);
    }

    public boolean isPlaying() {
        return mediaPlayer != null && mediaPlayer.isPlaying();
    }

    public int getCurrentSongIndex() {
        return currentSongIndex;
    }

    public void setIsRepeatOne(boolean repeat) {
        this.isRepeatOne = repeat;
    }

    // --- LISTENERS DO MEDIAPLAYER ---

    @Override
    public void onPrepared(MediaPlayer mp) {
        mp.start();
        updateMediaMetadata();
        updateMediaSessionState(PlaybackStateCompat.STATE_PLAYING);
    }

    @Override
    public void onCompletion(MediaPlayer mp) {
        if (isRepeatOne) {
            mp.seekTo(0);
            mp.start();
        } else {
            mediaSession.getController().getTransportControls().skipToNext();
        }
    }

    @Override
    public boolean onError(MediaPlayer mp, int what, int extra) {
        Log.e(TAG, "MediaPlayer Error: " + what + ", " + extra);
        mp.reset();
        updateMediaSessionState(PlaybackStateCompat.STATE_ERROR);
        return true;
    }

    // --- LÓGICA DA MEDIASESSION ---

    private void updateMediaSessionState(int state) {
        long position = mediaPlayer != null ? mediaPlayer.getCurrentPosition() : 0;
        PlaybackStateCompat.Builder stateBuilder = new PlaybackStateCompat.Builder()
                .setActions(PlaybackStateCompat.ACTION_PLAY | PlaybackStateCompat.ACTION_PAUSE |
                        PlaybackStateCompat.ACTION_PLAY_PAUSE | PlaybackStateCompat.ACTION_SKIP_TO_NEXT |
                        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS | PlaybackStateCompat.ACTION_SEEK_TO)
                .setState(state, position, 1.0f);
        mediaSession.setPlaybackState(stateBuilder.build());

        if (state == PlaybackStateCompat.STATE_PLAYING) {
            startForeground(NOTIFICATION_ID, buildNotification());
            startSeekBarUpdater();
            if (listener != null) listener.onPlaybackStatusChanged(true);
        } else {
            stopForeground(false);
            stopSeekBarUpdater();
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            nm.notify(NOTIFICATION_ID, buildNotification());
            if (listener != null) listener.onPlaybackStatusChanged(false);
        }
    }

    private void updateMediaMetadata() {
        if (currentSong == null) return;
        Bitmap albumArt = BitmapFactory.decodeResource(getResources(), R.drawable.ic_music_note); // Imagem padrão

        MediaMetadataCompat.Builder metadataBuilder = new MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, currentSong.getTitle())
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, currentSong.getArtist())
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, getDuration())
                .putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, albumArt);
        mediaSession.setMetadata(metadataBuilder.build());
    }

    private class MediaSessionCallback extends MediaSessionCompat.Callback {
        @Override
        public void onPlay() {
            resumePlayback();
        }

        @Override
        public void onPause() {
            pausePlayback();
        }

        @Override
        public void onSkipToNext() {
            if (songList != null && !songList.isEmpty()) {
                int nextIndex = (currentSongIndex + 1) % songList.size();
                playSong(songList.get(nextIndex), nextIndex);
            }
        }

        @Override
        public void onSkipToPrevious() {
            if (songList != null && !songList.isEmpty()) {
                int prevIndex = (currentSongIndex - 1 + songList.size()) % songList.size();
                playSong(songList.get(prevIndex), prevIndex);
            }
        }

        @Override
        public void onSeekTo(long pos) {
            seekTo((int) pos);
        }
    }

    private long getDuration() {
        try {
            return mediaPlayer.getDuration();
        } catch (Exception e) {
            return 0;
        }
    }

    // --- NOTIFICAÇÃO ---

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Controle de Música", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    private Notification buildNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        MediaStyle mediaStyle = new MediaStyle()
                .setMediaSession(mediaSession.getSessionToken())
                .setShowActionsInCompactView(0, 1, 2);

        int playPauseIcon = isPlaying() ? R.drawable.ic_pause : R.drawable.play_arrow;
        String playPauseText = isPlaying() ? "Pause" : "Play";

        NotificationCompat.Action prevAction = new NotificationCompat.Action(R.drawable.ic_prev, "Previous",
                MediaButtonReceiver.buildMediaButtonPendingIntent(this, PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS));

        NotificationCompat.Action playPauseAction = new NotificationCompat.Action(playPauseIcon, playPauseText,
                MediaButtonReceiver.buildMediaButtonPendingIntent(this, PlaybackStateCompat.ACTION_PLAY_PAUSE));

        NotificationCompat.Action nextAction = new NotificationCompat.Action(R.drawable.ic_next, "Next",
                MediaButtonReceiver.buildMediaButtonPendingIntent(this, PlaybackStateCompat.ACTION_SKIP_TO_NEXT));

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(currentSong != null ? currentSong.getTitle() : "Nenhuma Música")
                .setContentText(currentSong != null ? currentSong.getArtist() : "")
                .setSmallIcon(R.drawable.ic_music_note)
                .setContentIntent(contentIntent)
                .setDeleteIntent(MediaButtonReceiver.buildMediaButtonPendingIntent(this, PlaybackStateCompat.ACTION_STOP))
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .addAction(prevAction)
                .addAction(playPauseAction)
                .addAction(nextAction)
                .setStyle(mediaStyle)
                .build();
    }

    // --- SEEKBAR UPDATER ---
    private void setupSeekBarUpdater() {
        updateSeekBarRunnable = () -> {
            if (isPlaying() && listener != null) {
                listener.onProgressUpdate(mediaPlayer.getCurrentPosition(), mediaPlayer.getDuration());
            }
            handler.postDelayed(updateSeekBarRunnable, 1000);
        };
    }

    private void startSeekBarUpdater() {
        handler.removeCallbacks(updateSeekBarRunnable);
        handler.post(updateSeekBarRunnable);
    }

    private void stopSeekBarUpdater() {
        handler.removeCallbacks(updateSeekBarRunnable);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mediaSession.release();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        stopSeekBarUpdater();
        stopForeground(true);
    }
}