package uk.ac.wlv.blogapp.data.repository;

import android.app.Application;
import android.os.AsyncTask;

import androidx.lifecycle.LiveData;

import java.util.List;

import uk.ac.wlv.blogapp.data.dao.ShareHistoryDao;
import uk.ac.wlv.blogapp.data.database.AppDatabase;
import uk.ac.wlv.blogapp.data.model.ShareHistory;
import uk.ac.wlv.blogapp.data.model.ShareHistoryWithPost;

public class ShareRepository {
    private ShareHistoryDao shareHistoryDao;
    private LiveData<List<ShareHistory>> allShareHistory;

    public ShareRepository(Application application) {
        AppDatabase database = AppDatabase.getInstance(application);
        shareHistoryDao = database.shareHistoryDao();
        allShareHistory = shareHistoryDao.getAllShareHistory();
    }

    public LiveData<List<ShareHistory>> getAllShareHistory() {
        return allShareHistory;
    }

    public LiveData<List<ShareHistory>> getShareHistoryForPost(long postId) {
        return shareHistoryDao.getShareHistoryForPost(postId);
    }

    public LiveData<List<ShareHistory>> searchShareHistory(String query) {
        return shareHistoryDao.searchShareHistory(query);
    }

    public void insert(ShareHistory shareHistory) {
        new InsertShareHistoryAsyncTask(shareHistoryDao).execute(shareHistory);
    }

    public int getShareCountForPost(long postId) {
        try {
            return new GetShareCountAsyncTask(shareHistoryDao).execute(postId).get();
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    // New methods for ShareHistoryWithPost
    public LiveData<List<ShareHistoryWithPost>> getAllShareHistoryWithPost() {
        return shareHistoryDao.getAllShareHistoryWithPost();
    }

    public LiveData<List<ShareHistoryWithPost>> getShareHistoryWithPostForPost(long postId) {
        return shareHistoryDao.getShareHistoryWithPostForPost(postId);
    }

    public LiveData<List<ShareHistoryWithPost>> searchShareHistoryWithPost(String query) {
        return shareHistoryDao.searchShareHistoryWithPost(query);
    }

    private static class InsertShareHistoryAsyncTask extends AsyncTask<ShareHistory, Void, Void> {
        private ShareHistoryDao shareHistoryDao;

        InsertShareHistoryAsyncTask(ShareHistoryDao shareHistoryDao) {
            this.shareHistoryDao = shareHistoryDao;
        }

        @Override
        protected Void doInBackground(ShareHistory... shareHistories) {
            shareHistoryDao.insert(shareHistories[0]);
            return null;
        }
    }

    private static class GetShareCountAsyncTask extends AsyncTask<Long, Void, Integer> {
        private ShareHistoryDao shareHistoryDao;

        GetShareCountAsyncTask(ShareHistoryDao shareHistoryDao) {
            this.shareHistoryDao = shareHistoryDao;
        }

        @Override
        protected Integer doInBackground(Long... postIds) {
            return shareHistoryDao.getShareCountForPost(postIds[0]);
        }
    }
}