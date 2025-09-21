package uk.ac.wlv.blogapp.data.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import uk.ac.wlv.blogapp.data.dao.PostDao;
import uk.ac.wlv.blogapp.data.dao.ShareHistoryDao;
import uk.ac.wlv.blogapp.data.dao.UserDao;
import uk.ac.wlv.blogapp.data.model.Post;
import uk.ac.wlv.blogapp.data.model.ShareHistory;
import uk.ac.wlv.blogapp.data.model.UserEntity;

@Database(entities = {Post.class, ShareHistory.class, UserEntity.class}, version = 3, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    private static final String DATABASE_NAME = "blog_database";
    private static volatile AppDatabase instance;

    public abstract PostDao postDao();
    public abstract ShareHistoryDao shareHistoryDao();
    public abstract UserDao userDao();

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            DATABASE_NAME)
                    .fallbackToDestructiveMigration()
                    .build();
        }
        return instance;
    }
}