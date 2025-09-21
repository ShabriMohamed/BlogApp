package uk.ac.wlv.blogapp.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import java.util.List;

import uk.ac.wlv.blogapp.data.model.ShareHistory;
import uk.ac.wlv.blogapp.data.model.ShareHistoryWithPost;
import uk.ac.wlv.blogapp.data.repository.ShareRepository;

public class ShareViewModel extends AndroidViewModel {
    private ShareRepository repository;
    private LiveData<List<ShareHistory>> allShareHistory;

    public ShareViewModel(@NonNull Application application) {
        super(application);
        repository = new ShareRepository(application);
        allShareHistory = repository.getAllShareHistory();
    }

    public LiveData<List<ShareHistory>> getAllShareHistory() {
        return allShareHistory;
    }

    public LiveData<List<ShareHistory>> getShareHistoryForPost(long postId) {
        return repository.getShareHistoryForPost(postId);
    }

    public LiveData<List<ShareHistory>> searchShareHistory(String query) {
        return repository.searchShareHistory(query);
    }

    public void addShareRecord(ShareHistory shareHistory) {
        repository.insert(shareHistory);
    }

    public int getShareCountForPost(long postId) {
        return repository.getShareCountForPost(postId);
    }

    // New methods for ShareHistoryWithPost
    public LiveData<List<ShareHistoryWithPost>> getAllShareHistoryWithPost() {
        return repository.getAllShareHistoryWithPost();
    }

    public LiveData<List<ShareHistoryWithPost>> getShareHistoryWithPostForPost(long postId) {
        return repository.getShareHistoryWithPostForPost(postId);
    }

    public LiveData<List<ShareHistoryWithPost>> searchShareHistoryWithPost(String query) {
        return repository.searchShareHistoryWithPost(query);
    }
}