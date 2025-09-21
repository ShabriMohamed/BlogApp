package uk.ac.wlv.blogapp.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

import uk.ac.wlv.blogapp.data.model.ShareHistory;
import uk.ac.wlv.blogapp.data.model.ShareHistoryWithPost;

@Dao
public interface ShareHistoryDao {
    @Insert
    long insert(ShareHistory shareHistory);

    @Query("SELECT * FROM share_history WHERE postId = :postId ORDER BY timestamp DESC")
    LiveData<List<ShareHistory>> getShareHistoryForPost(long postId);

    @Query("SELECT * FROM share_history ORDER BY timestamp DESC")
    LiveData<List<ShareHistory>> getAllShareHistory();

    @Query("SELECT * FROM share_history WHERE recipientName LIKE '%' || :query || '%' OR recipientContact LIKE '%' || :query || '%' OR platform LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    LiveData<List<ShareHistory>> searchShareHistory(String query);

    @Query("SELECT COUNT(*) FROM share_history WHERE postId = :postId")
    int getShareCountForPost(long postId);

    @Transaction
    @Query("SELECT * FROM share_history ORDER BY timestamp DESC")
    LiveData<List<ShareHistoryWithPost>> getAllShareHistoryWithPost();

    @Transaction
    @Query("SELECT * FROM share_history WHERE postId = :postId ORDER BY timestamp DESC")
    LiveData<List<ShareHistoryWithPost>> getShareHistoryWithPostForPost(long postId);

    @Transaction
    @Query("SELECT * FROM share_history WHERE recipientName LIKE '%' || :query || '%' OR recipientContact LIKE '%' || :query || '%' OR platform LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    LiveData<List<ShareHistoryWithPost>> searchShareHistoryWithPost(String query);


}
