package com.example.minhamusica.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;

/**
 * Entidade de referência cruzada para o relacionamento muitos-para-muitos entre playlists e músicas.
 * As chaves primárias são a combinação do ID da playlist e do ID da música.
 */
@Entity(primaryKeys = {"playlistId", "songId"},
        // Define as chaves estrangeiras para garantir a integridade referencial
        foreignKeys = {
                // Relaciona playlistId com a PlaylistEntity
                @androidx.room.ForeignKey(entity = PlaylistEntity.class,
                        parentColumns = "id",
                        childColumns = "playlistId",
                        onDelete = androidx.room.ForeignKey.CASCADE),
                // Relaciona songId com a Song (embora Song não seja uma @Entity do Room,
                // mantemos aqui o conceito lógico, mas o Room só pode verificar entidades reais).
                // Como Song não é @Entity, a chave estrangeira do Room para Song pode ser omitida
                // ou ajustada dependendo da sua arquitetura exata de dados de música.
        })
public class PlaylistSongCrossRef {

    public final int playlistId;

    // Assumindo que o ID da música é uma String (como a URI ou um path)
    @NonNull
    public final String songId;

    public PlaylistSongCrossRef(int playlistId, @NonNull String songId) {
        this.playlistId = playlistId;
        this.songId = songId;
    }

    // Opcional: Getters para facilitar o acesso
    public int getPlaylistId() {
        return playlistId;
    }

    @NonNull
    public String getSongId() {
        return songId;
    }
}