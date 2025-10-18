package com.example.minhamusica.model;

public class Song {
    private String id;
    private String title;
    private String artist;
    private String path; // Caminho para o arquivo de áudio (URI/Path)
    private String albumArtPath; // Caminho para a imagem da capa (opcional)

    public Song(String id, String title, String artist, String path, String albumArtPath) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.path = path;
        this.albumArtPath = albumArtPath;
    }

    // Getters
    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getArtist() { return artist; }
    public String getPath() { return path; }
    public String getAlbumArtPath() { return albumArtPath; }
}