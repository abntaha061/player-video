package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        MediaFile::class,
        Playlist::class,
        PlaylistItem::class,
        WatchHistory::class,
        NetworkStream::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MediaDatabase : RoomDatabase() {

    abstract fun mediaDao(): MediaDao

    companion object {
        @Volatile
        private var INSTANCE: MediaDatabase? = null

        fun getDatabase(context: Context): MediaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MediaDatabase::class.java,
                    "puer_player_database"
                )
                .fallbackToDestructiveMigration()
                .addCallback(DatabaseCallback())
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        val dao = database.mediaDao()
                        
                        // Populate some sample high-quality files and streams
                        val sampleVideos = listOf(
                            MediaFile(
                                path = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                                name = "Big Buck Bunny (MP4)",
                                folderPath = "Online Streams",
                                size = 27613494,
                                duration = 596000, // 9 min 56 s
                                width = 1280,
                                height = 720
                            ),
                            MediaFile(
                                path = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                                name = "Sintel short film (HQ)",
                                folderPath = "Online Streams",
                                size = 34502123,
                                duration = 520000, 
                                width = 1280,
                                height = 720
                            ),
                            MediaFile(
                                path = "https://playertest.longtailvideo.com/adaptive/oceans/oceans.m3u8",
                                name = "Oceans Adaptive Stream (HLS)",
                                folderPath = "Online Streams",
                                size = 0,
                                duration = 120000,
                                width = 1920,
                                height = 1080
                            ),
                            MediaFile(
                                path = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                                name = "Big Buck Bunny Adaptive Stream (HLS)",
                                folderPath = "Online Streams",
                                size = 0,
                                duration = 600000,
                                width = 1920,
                                height = 1080
                            )
                        )
                        dao.insertMediaFiles(sampleVideos)

                        // Populate pre-loaded Network streaming catalog items
                        dao.insertNetworkStream(
                            NetworkStream(
                                title = "Big Buck Bunny (Direct MP4)",
                                url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                                type = "HTTP/MP4"
                            )
                        )
                        dao.insertNetworkStream(
                            NetworkStream(
                                title = "Tears of Steel (VFX Movie HD)",
                                url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                                type = "HTTP/MP4"
                            )
                        )
                        dao.insertNetworkStream(
                            NetworkStream(
                                title = "Oceans Live Stream (HLS)",
                                url = "https://playertest.longtailvideo.com/adaptive/oceans/oceans.m3u8",
                                type = "HLS"
                            )
                        )
                        dao.insertNetworkStream(
                            NetworkStream(
                                title = "Big Buck Bunny Live Stream (Mux HLS)",
                                url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                                type = "HLS"
                            )
                        )

                        // Populate standard Playlists
                        val samplePlaylistId = dao.insertPlaylist(
                            Playlist(name = "My Favorites Pack")
                        )
                        // Add items to this playlist referencing the inserted sample media
                        dao.insertPlaylistItem(
                            PlaylistItem(playlistId = samplePlaylistId, mediaId = 1L, orderIndex = 0)
                        )
                        dao.insertPlaylistItem(
                            PlaylistItem(playlistId = samplePlaylistId, mediaId = 2L, orderIndex = 1)
                        )
                    }
                }
            }
        }
    }
}
