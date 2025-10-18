package com.example.minhamusica.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface SongDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(SongEntity song);

    @Query("SELECT * FROM songs")
    List<SongEntity> getAllSongs();

    @Query("SELECT * FROM songs WHERE id = :songId")
    SongEntity getSongById(int songId);

    // Você pode adicionar consultas mais complexas aqui
}