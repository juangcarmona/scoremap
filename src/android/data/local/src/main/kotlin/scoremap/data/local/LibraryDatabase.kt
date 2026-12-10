package scoremap.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

internal const val LIBRARY_SCHEMA_VERSION = 8

@Database(
    entities = [
        MetaRow::class, ReceiptRow::class, SongRow::class, SectionRow::class, SetRow::class,
        SetMemberRow::class, RevisionRow::class, RevisionSectionRow::class, PurgedRow::class, AttachmentRow::class,
    ],
    version = LIBRARY_SCHEMA_VERSION,
    exportSchema = true,
)
internal abstract class LibraryDatabase : RoomDatabase() {
    abstract fun meta(): MetaDao

    abstract fun reads(): ReadDao

    abstract fun clears(): ClearDao

    abstract fun inserts(): InsertDao
}
