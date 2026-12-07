package com.example.iptvplayer.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Delete
import androidx.room.Update
import androidx.room.TypeConverters
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(channels: List<Channel>)

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId ORDER BY name ASC")
    fun getChannelsByPlaylist(playlistId: String): Flow<List<Channel>>

    @Query("SELECT * FROM channels WHERE isFavorite = 1 ORDER BY name ASC")
    fun getFavoriteChannels(): Flow<List<Channel>>

    @Query("SELECT * FROM channels WHERE id = :id")
    suspend fun getChannelById(id: String): Channel?

    @Query("SELECT * FROM channels WHERE name LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchChannels(query: String): Flow<List<Channel>>

    @Query("SELECT DISTINCT group FROM channels WHERE playlistId = :playlistId AND group != '' ORDER BY group ASC")
    fun getGroups(playlistId: String): Flow<List<String>>

    @Query("SELECT * FROM channels WHERE playlistId = :playlistId AND group = :group ORDER BY name ASC")
    fun getChannelsByGroup(playlistId: String, group: String): Flow<List<Channel>>

    @Update
    suspend fun updateChannel(channel: Channel)

    @Delete
    suspend fun deleteChannel(channel: Channel)

    @Query("DELETE FROM channels WHERE playlistId = :playlistId")
    suspend fun deleteChannelsByPlaylist(playlistId: String)

    @Query("UPDATE channels SET lastPlayed = :time, playCount = playCount + 1 WHERE id = :id")
    suspend fun updatePlayStats(id: String, time: Long)
}

@Dao
interface PlaylistDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(playlists: List<Playlist>)

    @Query("SELECT * FROM playlists WHERE isEnabled = 1 ORDER BY name ASC")
    fun getEnabledPlaylists(): Flow<List<Playlist>>

    @Query("SELECT * FROM playlists ORDER BY name ASC")
    fun getAllPlaylists(): Flow<List<Playlist>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun getPlaylistById(id: String): Playlist?

    @Update
    suspend fun updatePlaylist(playlist: Playlist)

    @Delete
    suspend fun deletePlaylist(playlist: Playlist)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylistById(id: String)
}

@Dao
interface EpgProgramDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(programs: List<EpgProgram>)

    @Query("SELECT * FROM epg_programs WHERE channelId = :channelId AND endTime > :now ORDER BY startTime ASC LIMIT 1")
    suspend fun getCurrentProgram(channelId: String, now: Long): EpgProgram?

    @Query("SELECT * FROM epg_programs WHERE channelId = :channelId AND startTime > :now ORDER BY startTime ASC LIMIT 1")
    suspend fun getNextProgram(channelId: String, now: Long): EpgProgram?

    @Query("SELECT * FROM epg_programs WHERE channelId = :channelId AND startTime >= :start AND startTime < :end ORDER BY startTime ASC")
    suspend fun getProgramsForDay(channelId: String, start: Long, end: Long): List<EpgProgram>

    @Query("DELETE FROM epg_programs WHERE channelId = :channelId")
    suspend fun deleteByChannel(channelId: String)

    @Query("DELETE FROM epg_programs WHERE endTime < :now")
    suspend fun deleteOldPrograms(now: Long)
}

@Dao
interface EpgChannelDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(channels: List<EpgChannel>)

    @Query("SELECT * FROM epg_channels WHERE id = :id")
    suspend fun getById(id: String): EpgChannel?

    @Query("DELETE FROM epg_channels")
    suspend fun deleteAll()
}

@Database(
    entities = [
        Channel::class,
        Playlist::class,
        EpgProgram::class,
        EpgChannel::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun channelDao(): ChannelDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun epgProgramDao(): EpgProgramDao
    abstract fun epgChannelDao(): EpgChannelDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun initialize(context: Context) {
            if (INSTANCE == null) {
                synchronized(this) {
                    if (INSTANCE == null) {
                        INSTANCE = Room.databaseBuilder(
                            context.applicationContext,
                            AppDatabase::class.java,
                            "iptv_database"
                        ).build()
                    }
                }
            }
        }

        fun getInstance(context: Context): AppDatabase {
            if (INSTANCE == null) {
                initialize(context)
            }
            return INSTANCE!!
        }
    }
}

class Converters {
    @androidx.room.TypeConverter
    fun fromBoolean(value: Boolean?): Int = if (value == true) 1 else 0

    @androidx.room.TypeConverter
    fun toBoolean(value: Int): Boolean = value != 0
}
