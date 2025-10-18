package com.example.minhamusica.view; // Verifique o pacote

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.minhamusica.R;
import com.example.minhamusica.db.PlaylistEntity;
import java.util.List;

public class PlaylistAdapter extends RecyclerView.Adapter<PlaylistAdapter.PlaylistViewHolder> {
    // ... (Interfaces e construtor permanecem os mesmos)

    private List<PlaylistEntity> playlistList;
    private final OnPlaylistClickListener clickListener;
    private final OnPlaylistMenuClickListener menuClickListener;

    public interface OnPlaylistClickListener { void onPlaylistClick(PlaylistEntity playlist); }
    public interface OnPlaylistMenuClickListener { void onPlaylistMenuClick(PlaylistEntity playlist); }

    public PlaylistAdapter(List<PlaylistEntity> playlists, OnPlaylistClickListener clickListener, OnPlaylistMenuClickListener menuClickListener) {
        this.playlistList = playlists;
        this.clickListener = clickListener;
        this.menuClickListener = menuClickListener;
    }

    // --- ViewHolder Sincronizado ---
    public static class PlaylistViewHolder extends RecyclerView.ViewHolder {
        public TextView nameTextView;
        public TextView countTextView;
        public ImageView menuImageView;

        public PlaylistViewHolder(@NonNull View itemView) {
            super(itemView);
            // --- SINCRONIZADO: Usando os IDs do seu list_item_playlist.xml ---
            nameTextView = itemView.findViewById(R.id.tv_playlist_name);
            countTextView = itemView.findViewById(R.id.tv_song_count);
            menuImageView = itemView.findViewById(R.id.iv_playlist_menu);
        }

        public void bind(final PlaylistEntity playlist, final OnPlaylistClickListener listener, final OnPlaylistMenuClickListener menuListener) {
            nameTextView.setText(playlist.getName());
            String songCountText = playlist.getSongCount() + " músicas"; // Supondo que você atualize este campo
            countTextView.setText(songCountText);
            itemView.setOnClickListener(v -> listener.onPlaylistClick(playlist));
            menuImageView.setOnClickListener(v -> menuListener.onPlaylistMenuClick(playlist));
        }
    }

    // ... (O resto da classe PlaylistAdapter continua igual)
    @NonNull
    @Override
    public PlaylistViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_playlist, parent, false);
        return new PlaylistViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PlaylistViewHolder holder, int position) {
        holder.bind(playlistList.get(position), clickListener, menuClickListener);
    }

    @Override
    public int getItemCount() {
        return playlistList.size();
    }

    public void updatePlaylists(List<PlaylistEntity> newPlaylists) {
        this.playlistList = newPlaylists;
        notifyDataSetChanged();
    }
}