package uk.ac.wlv.blogapp.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import uk.ac.wlv.blogapp.data.model.Post;
import uk.ac.wlv.blogapp.data.repository.PostRepository;

public class PostViewModel extends AndroidViewModel {
    private PostRepository repository;
    private LiveData<List<Post>> allPosts;
    private MutableLiveData<Boolean> isSelectionMode = new MutableLiveData<>(false);
    private MutableLiveData<Set<Post>> selectedPosts = new MutableLiveData<>(new HashSet<>());

    public PostViewModel(@NonNull Application application) {
        super(application);
        repository = new PostRepository(application);
        allPosts = repository.getAllPosts();
    }

    public LiveData<List<Post>> getAllPosts() {
        return allPosts;
    }

    public LiveData<Post> getPostById(long id) {
        return repository.getPostById(id);
    }

    public LiveData<List<Post>> searchPosts(String query) {
        return repository.searchPosts(query);
    }

    public void insert(Post post) {
        repository.insert(post);
    }

    public void update(Post post) {
        repository.update(post);
    }

    public void delete(Post post) {
        repository.delete(post);
    }

    public void deleteMultiple(List<Post> posts) {
        repository.deleteMultiple(posts);
        // Clear selection after deletion
        clearSelection();
    }

    public void syncWithFirebase() {
        repository.syncWithFirebase();
    }

    // Selection mode methods
    public LiveData<Boolean> getIsSelectionMode() {
        return isSelectionMode;
    }

    public void setSelectionMode(boolean selectionMode) {
        isSelectionMode.setValue(selectionMode);
        if (!selectionMode) {
            clearSelection();
        }
    }

    public LiveData<Set<Post>> getSelectedPosts() {
        return selectedPosts;
    }

    public void togglePostSelection(Post post) {
        Set<Post> currentSelection = selectedPosts.getValue();
        if (currentSelection == null) {
            currentSelection = new HashSet<>();
        }

        Set<Post> newSelection = new HashSet<>(currentSelection);
        if (newSelection.contains(post)) {
            newSelection.remove(post);
        } else {
            newSelection.add(post);
        }

        selectedPosts.setValue(newSelection);

        // If no posts are selected, exit selection mode
        if (newSelection.isEmpty()) {
            setSelectionMode(false);
        } else if (!Boolean.TRUE.equals(isSelectionMode.getValue())) {
            setSelectionMode(true);
        }
    }

    public void selectAllPosts(List<Post> posts) {
        Set<Post> newSelection = new HashSet<>(posts);
        selectedPosts.setValue(newSelection);
        setSelectionMode(true);
    }

    public void clearSelection() {
        selectedPosts.setValue(new HashSet<>());
    }

    public void addToSelection(Post post) {
        Set<Post> currentSelection = selectedPosts.getValue();
        if (currentSelection == null) {
            currentSelection = new HashSet<>();
        }

        Set<Post> newSelection = new HashSet<>(currentSelection);
        newSelection.add(post);
        selectedPosts.setValue(newSelection);

        if (!Boolean.TRUE.equals(isSelectionMode.getValue())) {
            setSelectionMode(true);
        }
    }

    public void removeFromSelection(Post post) {
        Set<Post> currentSelection = selectedPosts.getValue();
        if (currentSelection == null) {
            return;
        }

        Set<Post> newSelection = new HashSet<>(currentSelection);
        newSelection.remove(post);
        selectedPosts.setValue(newSelection);

        if (newSelection.isEmpty()) {
            setSelectionMode(false);
        }
    }
}
