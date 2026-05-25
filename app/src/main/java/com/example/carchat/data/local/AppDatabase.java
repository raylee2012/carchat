package com.example.carchat.data.local;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.example.carchat.data.local.dao.MessageDao;
import com.example.carchat.data.local.dao.SessionDao;
import com.example.carchat.data.local.entity.MessageEntity;
import com.example.carchat.data.local.entity.SessionEntity;

@Database(entities = {SessionEntity.class, MessageEntity.class}, version = 3, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase INSTANCE;

    public abstract SessionDao sessionDao();
    public abstract MessageDao messageDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                        context.getApplicationContext(),
                        AppDatabase.class,
                        "carchat_db"
                    ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build();
                }
            }
        }
        return INSTANCE;
    }

    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE messages ADD COLUMN tool_call_id TEXT");
            db.execSQL("ALTER TABLE messages ADD COLUMN tool_calls_json TEXT");
            db.execSQL("ALTER TABLE messages ADD COLUMN mode TEXT");
            db.execSQL("ALTER TABLE messages ADD COLUMN original_user_text TEXT");
        }
    };

    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE sessions ADD COLUMN last_response_id TEXT");
        }
    };
}
