package com.example.minhamusica.db;

import androidx.room.Embedded;
import androidx.room.Junction;
import androidx.room.Relation;
import com.example.minhamusica.model.Song;
import java.util.List;

/**
 * Classe para obter uma Playlist e todas as suas Músicas,
 * usando a relação Muitos-para-Muitos.
 */
public class PlaylistWithSongs {

    @Embedded
    public PlaylistEntity playlist;

    @Relation(
            parentColumn = "id", // ID da PlaylistEntity
            entity = SongEntity.class, // A entidade que queremos buscar (SongEntity)
            entityColumn = "id", // ID da SongEntity
            associateBy = @Junction(
                    value = PlaylistSongCrossRef.class, // Tabela de ligação
                    parentColumn = "playlistId", // Coluna na CrossRef que aponta para a Playlist
                    entityColumn = "songId" // Coluna na CrossRef que aponta para a Música
            )
    )
    public List<Song> songs;
}