package com.example.minhamusica.db;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "songs")
public class SongEntity {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String title;
    public String artist;
    public String path;
    public String albumArtPath;

    // Construtor para Room (opcional, mas bom para testes)
    public SongEntity(String title, String artist, String path, String albumArtPath) {
        this.title = title;
        this.artist = artist;
        this.path = path;
        this.albumArtPath = albumArtPath;
    }

    // Getters and Setters (Omissos para brevidade, mas devem existir)
}