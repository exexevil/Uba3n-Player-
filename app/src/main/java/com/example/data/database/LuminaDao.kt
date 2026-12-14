package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LuminaDao {
    // --- Media States ---
    @Query("SELECT * FROM media_states")
    fun observeAllMediaStates(): Flow<List<MediaStateEntity>>

    @Query("SELECT * FROM media_states")
    suspend fun getAllMediaStatesOnce(): List<MediaStateEntity>

    @Query("SELECT * FROM media_states WHERE mediaKey = :mediaKey LIMIT 1")
    suspend fun getMediaState(mediaKey: String): MediaStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaState(state: MediaStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaStates(states: List<MediaStateEntity>)

    @Query("UPDATE media_states SET isHidden = 0 WHERE isHidden = 1")
    suspend fun unhideAllMedia()

    // --- Playlists ---
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    suspend fun getPlaylistsOnce(): List<PlaylistEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("SELECT * FROM playlist_items ORDER BY position ASC")
    fun observeAllPlaylistItems(): Flow<List<PlaylistItemEntity>>

    @Query("SELECT * FROM playlist_items WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getPlaylistItemsOnce(playlistId: Long): List<PlaylistItemEntity>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun getMaxPlaylistPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylistItem(item: PlaylistItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylistItems(items: List<PlaylistItemEntity>)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaKey = :mediaKey")
    suspend fun removePlaylistItem(playlistId: Long, mediaKey: String)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun clearPlaylistItems(playlistId: Long)

    @Transaction
    suspend fun replacePlaylistItems(playlistId: Long, mediaKeys: List<String>) {
        clearPlaylistItems(playlistId)
        val entities = mediaKeys.distinct().mapIndexed { idx, key ->
            PlaylistItemEntity(playlistId = playlistId, mediaKey = key, position = idx)
        }
        upsertPlaylistItems(entities)
    }

    // --- Custom Themes ---
    @Query("SELECT * FROM custom_themes ORDER BY updatedAt DESC")
    fun observeCustomThemes(): Flow<List<CustomThemeEntity>>

    @Query("SELECT * FROM custom_themes ORDER BY updatedAt DESC")
    suspend fun getCustomThemesOnce(): List<CustomThemeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomTheme(theme: CustomThemeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomThemes(themes: List<CustomThemeEntity>)

    @Query("DELETE FROM custom_themes WHERE id = :themeId")
    suspend fun deleteCustomTheme(themeId: String)

    // --- Downloaded Subtitles ---
    @Query("SELECT * FROM downloaded_subtitles WHERE mediaKey = :mediaKey ORDER BY downloadedAt DESC")
    fun observeDownloadedSubtitles(mediaKey: String): Flow<List<DownloadedSubtitleEntity>>

    @Query("SELECT * FROM downloaded_subtitles WHERE mediaKey = :mediaKey ORDER BY downloadedAt DESC")
    suspend fun getDownloadedSubtitlesOnce(mediaKey: String): List<DownloadedSubtitleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownloadedSubtitle(sub: DownloadedSubtitleEntity): Long

    @Query("DELETE FROM downloaded_subtitles WHERE id = :id")
    suspend fun deleteDownloadedSubtitle(id: Long)
}
