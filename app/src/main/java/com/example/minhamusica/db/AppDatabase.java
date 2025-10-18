package com.example.minhamusica.db;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.minhamusica.db.PlaylistEntity;
import com.example.minhamusica.db.PlaylistSongCrossRef;

// 1. ANOTAÇÃO FUNDAMENTAL:
// - entities: Lista todas as tabelas (entidades) que o Room deve criar e gerenciar.
// - version: O NÚMERO DEVE SER INCREMENTADO para forçar a migração/recriação do DB.
@Database(entities = {
        PlaylistEntity.class,
        PlaylistSongCrossRef.class
        // Adicione aqui outras entidades principais que você possa ter (ex: SongEntity, se usada)
},
        version = 3, // <-- Use 3 (ou um número maior se já usou 2)
        exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    // 2. DATA ACCESS OBJECTS (DAOs):
    // O Room fornece a implementação desses métodos para acessar o banco de dados.
    public abstract PlaylistDao playlistDao();

    // Se você tiver um DAO principal para músicas/dados gerais:
    // public abstract MusicDao musicDao();

    // --- Singleton Pattern (Para garantir uma única instância do DB) ---
    private static volatile AppDatabase INSTANCE;
    private static final String DATABASE_NAME = "minhamusica_database";

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class,
                                    DATABASE_NAME)
                            // ESSENCIAL: Se a versão mudar e você não tiver um script de migração,
                            // isso apaga o DB antigo e o recria com as novas tabelas,
                            // resolvendo o erro de "no such table".
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}