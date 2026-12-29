package com.example.alistmpv.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** 弹幕服务器（对应混淆类 ta3：id, name, baseUrl, enabled ...）。 */
@Entity(tableName = "danmaku_servers")
data class DanmakuServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val baseUrl: String,
    val enabled: Boolean = true
)

/** 弹幕匹配缓存（对应 DanmakuMatchCache / DanmakuMatchRecord）。 */
@Entity(tableName = "danmaku_match_cache")
data class DanmakuMatchCacheEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cacheKey: String,
    val episodeId: Long,
    val animeTitle: String,
    val episodeTitle: String,
    val updatedAt: Long
)

/** 播放进度（对应 PlaybackStateRepository）。 */
@Entity(tableName = "playback_state")
data class PlaybackStateEntity(
    @PrimaryKey val mediaKey: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long
)

/** 最近播放（对应 RecentlyPlayedRepository）。 */
@Entity(tableName = "recent_played")
data class RecentPlayedEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val uri: String,
    val playedAt: Long
)

/** 网络存储连接配置（FTP / SMB / WebDAV）。 */
@Entity(tableName = "network_connections")
data class NetworkConnectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val protocol: String,
    val host: String,
    val port: Int,
    val path: String,
    val username: String,
    val password: String,
    val isAnonymous: Boolean = false,
    val useHttps: Boolean = false,
    val trustSelfSignedCert: Boolean = false,
    val displayOrder: Int = 0
)

@Dao
interface NetworkConnectionDao {
    @Query("SELECT * FROM network_connections ORDER BY displayOrder, id")
    fun all(): Flow<List<NetworkConnectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: NetworkConnectionEntity): Long

    @Delete
    suspend fun delete(entity: NetworkConnectionEntity)
}

@Dao
interface DanmakuServerDao {
    @Query("SELECT * FROM danmaku_servers ORDER BY id")
    fun all(): Flow<List<DanmakuServerEntity>>

    @Query("SELECT * FROM danmaku_servers WHERE enabled = 1 ORDER BY id")
    fun enabled(): Flow<List<DanmakuServerEntity>>

    @Query("SELECT * FROM danmaku_servers WHERE id = :id")
    suspend fun byId(id: Long): DanmakuServerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DanmakuServerEntity): Long

    @Update
    suspend fun update(entity: DanmakuServerEntity)

    @Delete
    suspend fun delete(entity: DanmakuServerEntity)

    @Query("DELETE FROM danmaku_servers WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM danmaku_servers")
    suspend fun count(): Int
}

@Dao
interface DanmakuMatchCacheDao {
    @Query("SELECT * FROM danmaku_match_cache WHERE cacheKey = :key LIMIT 1")
    suspend fun find(key: String): DanmakuMatchCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DanmakuMatchCacheEntity): Long

    @Query("DELETE FROM danmaku_match_cache WHERE updatedAt < :before")
    suspend fun deleteOlderThan(before: Long)
}

@Dao
interface PlaybackStateDao {
    @Query("SELECT * FROM playback_state WHERE mediaKey = :key")
    suspend fun find(key: String): PlaybackStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PlaybackStateEntity)

    @Query("DELETE FROM playback_state")
    suspend fun clearAll()
}

@Dao
interface RecentPlayedDao {
    @Query("SELECT * FROM recent_played ORDER BY playedAt DESC LIMIT :limit")
    fun recent(limit: Int = 100): Flow<List<RecentPlayedEntity>>

    @Insert
    suspend fun insert(entity: RecentPlayedEntity): Long

    @Query("DELETE FROM recent_played")
    suspend fun clearAll()
}

/** 下载任务持久化（对应原版 AppDownload / AppDownloadStatus）。 */
@Entity(tableName = "download_tasks")
data class DownloadTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val filePath: String,
    val mode: String, // direct / hls
    val status: String, // QUEUED / RUNNING / PAUSED / DONE / ERROR
    val downloadedBytes: Long = 0,
    val totalBytes: Long = 0,
    val progressPercent: Int = 0,
    val message: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface DownloadTaskDao {
    @Query("SELECT * FROM download_tasks ORDER BY id DESC")
    fun all(): Flow<List<DownloadTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadTaskEntity): Long

    @Query("SELECT * FROM download_tasks WHERE id = :id")
    suspend fun byId(id: Long): DownloadTaskEntity?

    @Query("DELETE FROM download_tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM download_tasks WHERE status IN ('QUEUED','RUNNING','PAUSED')")
    suspend fun unfinished(): List<DownloadTaskEntity>
}

/** 音乐歌单与收藏（对应原版 musiclc PlaylistSong / Song 收藏）。 */
@Entity(tableName = "music_playlists")
data class MusicPlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "music_playlist_songs")
data class MusicPlaylistSongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val audioId: Long,
    val title: String,
    val artist: String,
    val uri: String,
    val durationMs: Long,
    val addedAt: Long = System.currentTimeMillis()
)

data class MusicPlaylistSummary(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val songCount: Int
)

@Dao
interface MusicPlaylistDao {
    @Query("SELECT * FROM music_playlists ORDER BY createdAt DESC")
    fun playlists(): Flow<List<MusicPlaylistEntity>>

    @Query(
        """
        SELECT p.id AS id, p.name AS name, p.createdAt AS createdAt,
               (SELECT COUNT(*) FROM music_playlist_songs s WHERE s.playlistId = p.id) AS songCount
        FROM music_playlists p
        ORDER BY p.createdAt DESC
        """
    )
    fun playlistSummaries(): Flow<List<MusicPlaylistSummary>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(entity: MusicPlaylistEntity): Long

    @Query("DELETE FROM music_playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM music_playlist_songs WHERE playlistId = :id")
    suspend fun deleteSongsOf(id: Long)

    @Query("SELECT * FROM music_playlist_songs WHERE playlistId = :playlistId ORDER BY addedAt")
    fun songs(playlistId: Long): Flow<List<MusicPlaylistSongEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSong(entity: MusicPlaylistSongEntity): Long

    @Query("DELETE FROM music_playlist_songs WHERE id = :id")
    suspend fun deleteSong(id: Long)
}

@Database(
    entities = [
        DanmakuServerEntity::class,
        DanmakuMatchCacheEntity::class,
        PlaybackStateEntity::class,
        RecentPlayedEntity::class,
        NetworkConnectionEntity::class,
        DownloadTaskEntity::class,
        MusicPlaylistEntity::class,
        MusicPlaylistSongEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun danmakuServerDao(): DanmakuServerDao
    abstract fun danmakuMatchCacheDao(): DanmakuMatchCacheDao
    abstract fun playbackStateDao(): PlaybackStateDao
    abstract fun recentPlayedDao(): RecentPlayedDao
    abstract fun networkConnectionDao(): NetworkConnectionDao
    abstract fun downloadTaskDao(): DownloadTaskDao
    abstract fun musicPlaylistDao(): MusicPlaylistDao

    companion object {
        /** v2 → v3：仅新增 download_tasks / music_playlists / music_playlist_songs 三张表，保留既有数据。 */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `download_tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `url` TEXT NOT NULL, `filePath` TEXT NOT NULL, `mode` TEXT NOT NULL, `status` TEXT NOT NULL, `downloadedBytes` INTEGER NOT NULL, `totalBytes` INTEGER NOT NULL, `progressPercent` INTEGER NOT NULL, `message` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `music_playlists` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `music_playlist_songs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `playlistId` INTEGER NOT NULL, `audioId` INTEGER NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `uri` TEXT NOT NULL, `durationMs` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL)")
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "alistmpv.db")
                .addMigrations(MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build()
    }
}
