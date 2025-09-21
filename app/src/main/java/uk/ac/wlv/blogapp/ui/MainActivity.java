package uk.ac.wlv.blogapp.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.ActionMode;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.app.ShareCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import uk.ac.wlv.blogapp.R;
import uk.ac.wlv.blogapp.adapter.PostAdapter;
import uk.ac.wlv.blogapp.data.model.Post;
import uk.ac.wlv.blogapp.data.model.ShareHistory;
import uk.ac.wlv.blogapp.utils.SessionManager;
import uk.ac.wlv.blogapp.viewmodel.AuthViewModel;
import uk.ac.wlv.blogapp.viewmodel.PostViewModel;
import uk.ac.wlv.blogapp.viewmodel.ShareViewModel;

public class MainActivity extends AppCompatActivity implements ActionMode.Callback {
    private static final int PERMISSION_REQUEST_CODE = 100;
    private static final String[] REQUIRED_PERMISSIONS = {
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.CAMERA
    };
    private PostViewModel postViewModel;
    private AuthViewModel authViewModel;
    private PostAdapter adapter;
    private RecyclerView recyclerView;
    private SearchView searchView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private FloatingActionButton fabAdd;
    private Toolbar toolbar;
    private ShareViewModel shareViewModel;
    private ActionMode actionMode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn() || sessionManager.getUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        checkPermissions();

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        recyclerView = findViewById(R.id.recyclerView);
        searchView = findViewById(R.id.searchView);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        fabAdd = findViewById(R.id.fabAdd);

        postViewModel = new ViewModelProvider(this).get(PostViewModel.class);
        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        shareViewModel = new ViewModelProvider(this).get(ShareViewModel.class);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setHasFixedSize(true);

        adapter = new PostAdapter(new PostAdapter.OnPostClickListener() {
            @Override
            public void onPostClick(Post post) {
                if (adapter.isSelectionMode()) {
                    postViewModel.togglePostSelection(post);
                } else {
                    Intent intent = new Intent(MainActivity.this, PostEditorActivity.class);
                    intent.putExtra("post_id", post.getId());
                    startActivity(intent);
                }
            }

            @Override
            public void onPostLongClick(Post post) {
                if (!adapter.isSelectionMode()) {
                    postViewModel.setSelectionMode(true);
                    postViewModel.togglePostSelection(post);
                }
            }

            @Override
            public void onPostShareClick(Post post) {
                sharePost(post);
            }

            @Override
            public void onSelectionModeChanged(boolean isSelectionMode) {
                if (isSelectionMode) {
                    if (actionMode == null) {
                        actionMode = startActionMode(MainActivity.this);
                    }
                } else {
                    if (actionMode != null) {
                        actionMode.finish();
                    }
                }
            }

            @Override
            public void onSelectionChanged(int selectedCount) {
                if (actionMode != null) {
                    actionMode.setTitle(selectedCount + " selected");
                }
            }
        });

        recyclerView.setAdapter(adapter);

        postViewModel.getAllPosts().observe(this, posts -> {
            adapter.submitList(posts);
        });

        postViewModel.getIsSelectionMode().observe(this, isSelectionMode -> {
            adapter.setSelectionMode(isSelectionMode);
            if (!isSelectionMode && actionMode != null) {
                actionMode.finish();
            }
        });

        postViewModel.getSelectedPosts().observe(this, selectedPosts -> {
            adapter.getSelectedPosts().clear();
            adapter.getSelectedPosts().addAll(selectedPosts);
            adapter.notifyDataSetChanged();
        });

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchPosts(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (newText.isEmpty()) {
                    postViewModel.getAllPosts().observe(MainActivity.this, posts -> {
                        adapter.submitList(posts);
                    });
                }
                return false;
            }
        });

        swipeRefreshLayout.setOnRefreshListener(() -> {
            postViewModel.syncWithFirebase();
            swipeRefreshLayout.setRefreshing(false);
        });

        fabAdd.setOnClickListener(v -> {
            if (adapter.isSelectionMode()) {
                postViewModel.setSelectionMode(false);
            } else {
                Intent intent = new Intent(MainActivity.this, PostEditorActivity.class);
                startActivity(intent);
            }
        });

        postViewModel.syncWithFirebase();
    }

    private void sharePost(Post post) {
        String title = post.getTitle() != null ? post.getTitle() : "";
        String content = post.getContent() != null ? post.getContent() : "";
        String text = "Title: " + title + "\n\n" + content;

        ShareCompat.IntentBuilder builder = ShareCompat.IntentBuilder.from(this)
                .setSubject(title)
                .setText(text);

        if (post.getImagePath() != null && !post.getImagePath().isEmpty()) {
            if (post.getImagePath().startsWith("http")) {
                builder.setText(text + "\n\nImage: " + post.getImagePath())
                        .setType("text/plain");
            } else {
                File imageFile = new File(post.getImagePath());
                if (imageFile.exists() && imageFile.canRead()) {
                    try {
                        Uri imageUri = FileProvider.getUriForFile(
                                this,
                                "uk.ac.wlv.blogapp.fileprovider",
                                imageFile
                        );
                        builder.setStream(imageUri)
                                .setType("image/*");
                    } catch (IllegalArgumentException e) {
                        Toast.makeText(this, "Unable to share image: Invalid file path", Toast.LENGTH_SHORT).show();
                        // Fallback to text-only sharing
                        builder.setText(text).setType("text/plain");
                    }
                } else {
                    Toast.makeText(this, "Unable to share image: File not found", Toast.LENGTH_SHORT).show();
                    // Fallback to text-only sharing
                    builder.setText(text).setType("text/plain");
                }
            }
        } else {
            builder.setType("text/plain");
        }

        ShareHistory shareHistory = new ShareHistory();
        shareHistory.setPostId(post.getId());
        shareHistory.setRecipientName("System Share");
        shareHistory.setRecipientContact("Various Apps");
        shareHistory.setPlatform("System Intent");
        shareHistory.setSuccessful(true);
        shareViewModel.addShareRecord(shareHistory);

        Intent shareIntent = builder.createChooserIntent();
        try {
            startActivity(shareIntent);
        } catch (Exception e) {
            Toast.makeText(this, "Error sharing post: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void searchPosts(String query) {
        postViewModel.searchPosts(query).observe(this, posts -> {
            adapter.submitList(posts);
        });
    }

    private void deleteSelectedPosts() {
        Set<Post> selectedPosts = postViewModel.getSelectedPosts().getValue();
        if (selectedPosts == null || selectedPosts.isEmpty()) {
            Toast.makeText(this, "No posts selected", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Delete Posts")
                .setMessage("Are you sure you want to delete " + selectedPosts.size() + " posts?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    postViewModel.deleteMultiple(new ArrayList<>(selectedPosts));
                    postViewModel.setSelectionMode(false);
                    Toast.makeText(this, "Posts deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void checkPermissions() {
        List<String> permissionsToRequest = new ArrayList<>();
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(permission);
            }
        }
        if (!permissionsToRequest.isEmpty()) {
            ActivityCompat.requestPermissions(this,
                    permissionsToRequest.toArray(new String[0]),
                    PERMISSION_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (!allGranted) {
                Toast.makeText(this, "Some permissions are required for full functionality", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        Animation scale = AnimationUtils.loadAnimation(this, R.anim.scale);
        View actionView = toolbar.findViewById(id);
        if (actionView != null) {
            actionView.startAnimation(scale);
        } else {
            toolbar.startAnimation(scale);
        }

        if (id == R.id.action_select_all) {
            if (postViewModel.getAllPosts().getValue() != null) {
                postViewModel.setSelectionMode(true);
                postViewModel.selectAllPosts(postViewModel.getAllPosts().getValue());
            }
            return true;
        } else if (id == R.id.action_sync) {
            postViewModel.syncWithFirebase();
            Toast.makeText(this, "Syncing with cloud...", Toast.LENGTH_SHORT).show();
            return true;
        } else if (id == R.id.action_share_history) {
            startActivity(new Intent(MainActivity.this, ShareHistoryActivity.class));
            return true;
        } else if (id == R.id.action_logout) {
            authViewModel.logOut();
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onMenuOpened(int featureId, Menu menu) {
        Animation scale = AnimationUtils.loadAnimation(this, R.anim.scale);
        toolbar.startAnimation(scale);
        return super.onMenuOpened(featureId, menu);
    }

    @Override
    public void onBackPressed() {
        if (adapter.isSelectionMode()) {
            postViewModel.setSelectionMode(false);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public boolean onCreateActionMode(ActionMode mode, Menu menu) {
        mode.getMenuInflater().inflate(R.menu.menu_selection, menu);
        return true;
    }

    @Override
    public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
        return true;
    }

    @Override
    public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
        if (item.getItemId() == R.id.action_delete) {
            deleteSelectedPosts();
            return true;
        }
        return false;
    }

    @Override
    public void onDestroyActionMode(ActionMode mode) {
        postViewModel.setSelectionMode(false);
        postViewModel.clearSelection();
        actionMode = null;
    }
}
