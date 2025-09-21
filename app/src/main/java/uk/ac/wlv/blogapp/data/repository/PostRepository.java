package uk.ac.wlv.blogapp.data.repository;

import android.app.Application;
import android.net.Uri;
import android.os.AsyncTask;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import uk.ac.wlv.blogapp.data.dao.PostDao;
import uk.ac.wlv.blogapp.data.database.AppDatabase;
import uk.ac.wlv.blogapp.data.model.Post;
import uk.ac.wlv.blogapp.data.model.User;
import uk.ac.wlv.blogapp.utils.NetworkUtils;
import uk.ac.wlv.blogapp.utils.SessionManager;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class PostRepository {
    private static final String TAG = "PostRepository";

    private PostDao postDao;
    private FirebaseFirestore firestore;
    private FirebaseStorage storage;
    private SessionManager sessionManager;
    private Application application;
    private Executor executor;

    public PostRepository(Application application) {
        this.application = application;
        AppDatabase database = AppDatabase.getInstance(application);
        postDao = database.postDao();
        firestore = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        sessionManager = new SessionManager(application);
        executor = Executors.newSingleThreadExecutor();
    }

    // Local database operations
    public LiveData<List<Post>> getAllPosts() {
        User user = sessionManager.getUser();
        if (user == null) {
            // Return empty list if user is not logged in
            MutableLiveData<List<Post>> emptyList = new MutableLiveData<>();
            emptyList.setValue(new ArrayList<>());
            return emptyList;
        }

        return postDao.getAllPosts(user.getUserId());
    }

    public LiveData<Post> getPostById(long id) {
        return postDao.getPostById(id);
    }

    public LiveData<List<Post>> searchPosts(String query) {
        String userId = sessionManager.getUser().getUserId();
        return postDao.searchPosts(query, userId);
    }

    public void insert(Post post) {
        new InsertPostAsyncTask(postDao).execute(post);

        // If network is available, upload to Firebase
        if (NetworkUtils.isNetworkAvailable(application)) {
            uploadPost(post);
        }
    }

    public void update(Post post) {
        new UpdatePostAsyncTask(postDao).execute(post);

        // If network is available and post is already uploaded, update in Firebase
        if (NetworkUtils.isNetworkAvailable(application) && post.isUploaded()) {
            updatePostInFirebase(post);
        }
    }

    public void delete(Post post) {
        new DeletePostAsyncTask(postDao).execute(post);

        // If network is available and post is already uploaded, delete from Firebase
        if (NetworkUtils.isNetworkAvailable(application) && post.isUploaded()) {
            deletePostFromFirebase(post);
        }
    }

    public void deleteMultiple(List<Post> posts) {
        new DeleteMultiplePostsAsyncTask(postDao).execute(posts);

        // If network is available, delete uploaded posts from Firebase
        if (NetworkUtils.isNetworkAvailable(application)) {
            for (Post post : posts) {
                if (post.isUploaded()) {
                    deletePostFromFirebase(post);
                }
            }
        }
    }

    // Firebase operations
    public void uploadPost(Post post) {
        // If post has image, upload it first
        if (post.getImagePath() != null && !post.getImagePath().isEmpty() && !post.getImagePath().startsWith("https://")) {
            Uri fileUri = Uri.fromFile(new File(post.getImagePath()));
            StorageReference imageRef = storage.getReference()
                    .child("images/" + post.getUserId() + "/" + System.currentTimeMillis() + ".jpg");

            imageRef.putFile(fileUri)
                    .continueWithTask(task -> {
                        if (!task.isSuccessful()) {
                            throw task.getException();
                        }
                        return imageRef.getDownloadUrl();
                    })
                    .addOnSuccessListener(uri -> {
                        // Now upload post with image URL
                        post.setImagePath(uri.toString());
                        uploadPostToFirestore(post);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error uploading image", e);
                    });
        } else {
            // Upload post without image or with already uploaded image
            uploadPostToFirestore(post);
        }
    }

    private void uploadPostToFirestore(Post post) {
        Map<String, Object> postMap = new HashMap<>();
        postMap.put("userId", post.getUserId());
        postMap.put("title", post.getTitle());
        postMap.put("content", post.getContent());
        postMap.put("timestamp", post.getTimestamp());
        postMap.put("imagePath", post.getImagePath());

        firestore.collection("posts")
                .add(postMap)
                .addOnSuccessListener(documentReference -> {
                    String remoteId = documentReference.getId();

                    // Mark post as uploaded in local database
                    executor.execute(() -> {
                        postDao.markAsUploaded(post.getId(), remoteId);
                    });

                    Log.d(TAG, "Post uploaded with ID: " + remoteId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error uploading post", e);
                });
    }

    private void updatePostInFirebase(Post post) {
        if (post.getRemoteId() == null) return;

        // If post has a new local image, upload it first
        if (post.getImagePath() != null && !post.getImagePath().isEmpty() && !post.getImagePath().startsWith("https://")) {
            Uri fileUri = Uri.fromFile(new File(post.getImagePath()));
            StorageReference imageRef = storage.getReference()
                    .child("images/" + post.getUserId() + "/" + System.currentTimeMillis() + ".jpg");

            imageRef.putFile(fileUri)
                    .continueWithTask(task -> {
                        if (!task.isSuccessful()) {
                            throw task.getException();
                        }
                        return imageRef.getDownloadUrl();
                    })
                    .addOnSuccessListener(uri -> {
                        // Now update post with image URL
                        post.setImagePath(uri.toString());
                        updatePostInFirestore(post);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error uploading image", e);
                    });
        } else {
            // Update post without changing image
            updatePostInFirestore(post);
        }
    }

    private void updatePostInFirestore(Post post) {
        Map<String, Object> postMap = new HashMap<>();
        postMap.put("title", post.getTitle());
        postMap.put("content", post.getContent());
        postMap.put("timestamp", post.getTimestamp());
        postMap.put("imagePath", post.getImagePath());

        firestore.collection("posts")
                .document(post.getRemoteId())
                .update(postMap)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Post updated in Firestore");
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating post in Firestore", e);
                });
    }

    private void deletePostFromFirebase(Post post) {
        if (post.getRemoteId() == null) return;

        // Delete post document
        firestore.collection("posts")
                .document(post.getRemoteId())
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Post deleted from Firestore");

                    // If post has image stored in Firebase Storage, delete it too
                    if (post.getImagePath() != null && post.getImagePath().startsWith("https://")) {
                        try {
                            StorageReference imageRef = storage.getReferenceFromUrl(post.getImagePath());
                            imageRef.delete()
                                    .addOnSuccessListener(aVoid2 -> {
                                        Log.d(TAG, "Post image deleted from Storage");
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "Error deleting post image from Storage", e);
                                    });
                        } catch (Exception e) {
                            Log.e(TAG, "Error getting reference from URL", e);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting post from Firestore", e);
                });
    }

    // Synchronization methods
    public void syncWithFirebase() {
        if (!NetworkUtils.isNetworkAvailable(application) || sessionManager.getUser() == null) {
            return;
        }

        String userId = sessionManager.getUser().getUserId();

        // 1. Upload local posts that haven't been uploaded yet
        executor.execute(() -> {
            List<Post> notUploadedPosts = postDao.getNotUploadedPosts(userId);
            for (Post post : notUploadedPosts) {
                uploadPost(post);
            }
        });

        // 2. Download posts from Firebase that aren't in local database
        long lastSyncTime = sessionManager.getLastSyncTime();

        firestore.collection("posts")
                .whereEqualTo("userId", userId)
                .whereGreaterThan("timestamp", lastSyncTime)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Post> newPosts = new ArrayList<>();

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        String remoteId = document.getId();

                        // Check if post already exists in local database
                        executor.execute(() -> {
                            Post existingPost = postDao.getPostByRemoteId(remoteId);

                            if (existingPost == null) {
                                // Post doesn't exist locally, add it
                                Post newPost = new Post();
                                newPost.setRemoteId(remoteId);
                                newPost.setTitle(document.getString("title"));
                                newPost.setContent(document.getString("content"));
                                newPost.setImagePath(document.getString("imagePath"));
                                newPost.setTimestamp(document.getLong("timestamp"));
                                newPost.setUserId(document.getString("userId"));
                                newPost.setUploaded(true);

                                postDao.insert(newPost);
                            }
                        });
                    }

                    // Update last sync time
                    sessionManager.setLastSyncTime(System.currentTimeMillis());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error syncing with Firebase", e);
                });
    }

    // AsyncTask classes for database operations
    private static class InsertPostAsyncTask extends AsyncTask<Post, Void, Void> {
        private PostDao postDao;

        InsertPostAsyncTask(PostDao postDao) {
            this.postDao = postDao;
        }

        @Override
        protected Void doInBackground(Post... posts) {
            long id = postDao.insert(posts[0]);
            posts[0].setId(id);
            return null;
        }
    }

    private static class UpdatePostAsyncTask extends AsyncTask<Post, Void, Void> {
        private PostDao postDao;

        UpdatePostAsyncTask(PostDao postDao) {
            this.postDao = postDao;
        }

        @Override
        protected Void doInBackground(Post... posts) {
            postDao.update(posts[0]);
            return null;
        }
    }

    private static class DeletePostAsyncTask extends AsyncTask<Post, Void, Void> {
        private PostDao postDao;

        DeletePostAsyncTask(PostDao postDao) {
            this.postDao = postDao;
        }

        @Override
        protected Void doInBackground(Post... posts) {
            postDao.delete(posts[0]);
            return null;
        }
    }

    private static class DeleteMultiplePostsAsyncTask extends AsyncTask<List<Post>, Void, Void> {
        private PostDao postDao;

        DeleteMultiplePostsAsyncTask(PostDao postDao) {
            this.postDao = postDao;
        }

        @SafeVarargs
        @Override
        protected final Void doInBackground(List<Post>... lists) {
            List<Long> ids = new ArrayList<>();
            for (Post post : lists[0]) {
                ids.add(post.getId());
            }
            postDao.deleteMultiple(ids);
            return null;
        }
    }
}