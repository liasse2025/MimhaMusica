package com.example.minhamusica.view; // <-- CORRIGIDO AQUI

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.minhamusica.R;
import com.example.minhamusica.model.Song;
import java.util.List;

public class SongsAdapter extends RecyclerView.Adapter<SongsAdapter.SongViewHolder> {

    private List<Song> songList;
    private final OnSongClickListener songClickListener;
    private final OnSongMenuClickListener songMenuClickListener;

    public interface OnSongClickListener {
        void onSongClick(Song song);
    }

    public interface OnSongMenuClickListener {
        void onSongMenuClick(Song song);
    }

    public SongsAdapter(List<Song> songs, OnSongClickListener clickListener, OnSongMenuClickListener menuClickListener) {
        this.songList = songs;
        this.songClickListener = clickListener;
        this.songMenuClickListener = menuClickListener;
    }

    @NonNull
    @Override
    public SongViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_song, parent, false);
        return new SongViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SongViewHolder holder, int position) {
        holder.bind(songList.get(position), songClickListener, songMenuClickListener);
    }

    @Override
    public int getItemCount() {
        return songList != null ? songList.size() : 0;
    }

    public void updateSongs(List<Song> newSongs) {
        this.songList = newSongs;
        notifyDataSetChanged();
    }

    public static class SongViewHolder extends RecyclerView.ViewHolder {
        TextView titleTextView;
        TextView artistTextView;
        ImageView menuImageView;

        public SongViewHolder(@NonNull View itemView) {
            super(itemView);
            titleTextView = itemView.findViewById(R.id.tv_song_title);
            artistTextView = itemView.findViewById(R.id.tv_song_artist);
            menuImageView = itemView.findViewById(R.id.iv_menu_options);
        }

        public void bind(final Song song, final OnSongClickListener clickListener, final OnSongMenuClickListener menuListener) {
            titleTextView.setText(song.getTitle());
            artistTextView.setText(song.getArtist());
            itemView.setOnClickListener(v -> clickListener.onSongClick(song));
            menuImageView.setOnClickListener(v -> menuListener.onSongMenuClick(song));
        }
    }
}