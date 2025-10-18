package com.example.minhamusica.db;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Entidade Room para armazenar dados de uma Playlist.
 */
@Entity(tableName = "playlist_table") // <--- ADICIONE ESTE ATRIBUTO
public class PlaylistEntity {

    @PrimaryKey(autoGenerate = true)
    private int id;

    // O nome da playlist
    private String name;

    // Campo para a contagem de músicas (opcional, pode ser zero)
    // Se você não usa este campo, é bom adicioná-lo ou removê-lo do PlaylistAdapter
    private int songCount;

    public PlaylistEntity(String name) {
        this.name = name;
        this.songCount = 0; // Inicializa com 0
    }

    // --- Getters e Setters (Obrigatórios para o Room) ---

    public int getId() {
        return id;
    }

    // O Room precisa de um Setter para a chave primária auto-gerada
    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getSongCount() {
        return songCount;
    }

    public void setSongCount(int songCount) {
        this.songCount = songCount;
    }
}