package uk.ac.wlv.blogapp.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import uk.ac.wlv.blogapp.data.model.Post;

import java.util.List;

@Dao
public interface PostDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Post post);

    @Update
    int update(Post post);

    @Delete
    void delete(Post post);

    @Query("DELETE FROM posts WHERE id IN (:ids)")
    void deleteMultiple(List<Long> ids);

    @Query("SELECT * FROM posts WHERE userId = :userId ORDER BY timestamp DESC")
    LiveData<List<Post>> getAllPosts(String userId);

    @Query("SELECT * FROM posts WHERE id = :id")
    LiveData<Post> getPostById(long id);

    @Query("SELECT * FROM posts WHERE userId = :userId AND (title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%')")
    LiveData<List<Post>> searchPosts(String query, String userId);

    @Query("SELECT * FROM posts WHERE isUploaded = 0 AND userId = :userId")
    List<Post> getNotUploadedPosts(String userId);

    @Query("UPDATE posts SET isUploaded = 1, remoteId = :remoteId WHERE id = :localId")
    void markAsUploaded(long localId, String remoteId);

    @Query("DELETE FROM posts WHERE userId = :userId")
    void deleteAllUserPosts(String userId);

    @Query("SELECT * FROM posts WHERE remoteId = :remoteId")
    Post getPostByRemoteId(String remoteId);
}