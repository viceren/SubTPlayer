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
}

@Dao
interface RecentPlayedDao {
    @Query("SELECT * FROM recent_played ORDER BY playedAt DESC LIMIT :limit")
    fun recent(limit: Int = 100): Flow<List<RecentPlayedEntity>>

    @Insert
    suspend fun insert(entity: RecentPlayedEntity): Long
}

@Database(
    entities = [
        DanmakuServerEntity::class,
        DanmakuMatchCacheEntity::class,
        PlaybackStateEntity::class,
        RecentPlayedEntity::class,
        NetworkConnectionEntity::class
    ],
    // v2: 新增 network_connections 表
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun danmakuServerDao(): DanmakuServerDao
    abstract fun danmakuMatchCacheDao(): DanmakuMatchCacheDao
    abstract fun playbackStateDao(): PlaybackStateDao
    abstract fun recentPlayedDao(): RecentPlayedDao
    abstract fun networkConnectionDao(): NetworkConnectionDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "alistmpv.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
