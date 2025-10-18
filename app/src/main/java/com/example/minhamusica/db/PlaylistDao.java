package com.example.minhamusica.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import static androidx.room.OnConflictStrategy.REPLACE;

@Dao
public interface PlaylistDao {

    // --- Métodos de CRUD para PlaylistEntity ---

    // Insere uma nova playlist. Usa REPLACE para evitar problemas se o ID for zero ou duplicado.
    @Insert(onConflict = REPLACE)
    void insert(PlaylistEntity playlist);

    // Atualiza uma playlist existente.
    @Update
    void update(PlaylistEntity playlist);

    // Deleta uma playlist.
    @Delete
    void delete(PlaylistEntity playlist);

    // Obtém todas as playlists e as ordena pelo nome (observável via LiveData)
    @Query("SELECT * FROM playlist_table ORDER BY name ASC")
    LiveData<List<PlaylistEntity>> getAllPlaylists();


    // --- Métodos para Relacionamento Playlist-Música ---

    // Adiciona uma música a uma playlist (insere na tabela de relacionamento PlaylistSongCrossRef)
    @Insert(onConflict = REPLACE) // Garante que não haverá duplicidade de relacionamento
    void insertPlaylistSongCrossRef(PlaylistSongCrossRef crossRef);

    // Obtém todos os IDs das músicas (songId, que é uma String) para uma playlist específica
    @Query("SELECT songId FROM PlaylistSongCrossRef WHERE playlistId = :playlistId")
    List<String> getSongIdsForPlaylist(int playlistId);

    // Obtém o número total de músicas em uma playlist (útil para exibição no Adapter)
    @Query("SELECT COUNT(songId) FROM PlaylistSongCrossRef WHERE playlistId = :playlistId")
    int getSongCountForPlaylist(int playlistId);

    // Remove uma música de uma playlist específica
    @Query("DELETE FROM PlaylistSongCrossRef WHERE playlistId = :playlistId AND songId = :songId")
    void deleteSongFromPlaylist(int playlistId, String songId);
}