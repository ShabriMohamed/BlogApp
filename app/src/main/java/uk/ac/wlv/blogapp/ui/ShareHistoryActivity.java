package uk.ac.wlv.blogapp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import uk.ac.wlv.blogapp.R;
import uk.ac.wlv.blogapp.adapter.ShareHistoryAdapter;
import uk.ac.wlv.blogapp.data.model.Post;
import uk.ac.wlv.blogapp.data.model.ShareHistoryWithPost;
import uk.ac.wlv.blogapp.viewmodel.ShareViewModel;

public class ShareHistoryActivity extends AppCompatActivity implements ShareHistoryAdapter.OnShareHistoryClickListener {

    private RecyclerView recyclerView;
    private ShareHistoryAdapter adapter;
    private SearchView searchView;
    private TextView tvEmptyState;
    private MaterialToolbar toolbar;
    private ShareViewModel viewModel;
    private SwipeRefreshLayout swipeRefreshLayout;
    private FloatingActionButton fabFilter;
    private CoordinatorLayout coordinatorLayout;
    private AppBarLayout appBarLayout;

    private long specificPostId = -1;
    private String currentSearchQuery = "";
    private boolean isSearching = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_share_history_enhanced);

        initViews();
        setupToolbar();
        setupRecyclerView();
        setupViewModel();
        setupSwipeRefresh();
        setupFab();
        setupAnimations();
        loadData();
    }

    private void initViews() {
        coordinatorLayout = findViewById(R.id.coordinatorLayout);
        appBarLayout = findViewById(R.id.appBarLayout);
        toolbar = findViewById(R.id.toolbar);
        recyclerView = findViewById(R.id.recyclerView);
        searchView = findViewById(R.id.searchView);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout);
        fabFilter = findViewById(R.id.fabFilter);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Share History");
        }


        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                performSearch(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                currentSearchQuery = newText;
                if (newText.isEmpty()) {
                    isSearching = false;
                    loadData();
                } else {
                    isSearching = true;
                    performSearch(newText);
                }
                return false;
            }
        });

        searchView.setOnCloseListener(() -> {
            isSearching = false;
            currentSearchQuery = "";
            loadData();
            return false;
        });
    }

    private void setupRecyclerView() {
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setHasFixedSize(true);

        adapter = new ShareHistoryAdapter(this);
        adapter.setOnShareHistoryClickListener(this);
        recyclerView.setAdapter(adapter);


        recyclerView.addItemDecoration(new androidx.recyclerview.widget.DividerItemDecoration(
                this, androidx.recyclerview.widget.DividerItemDecoration.VERTICAL));
    }

    private void setupViewModel() {
        viewModel = new ViewModelProvider(this).get(ShareViewModel.class);


        specificPostId = getIntent().getLongExtra("post_id", -1);
    }

    private void setupSwipeRefresh() {
        swipeRefreshLayout.setColorSchemeResources(
                R.color.teal_500,
                R.color.blue_500,
                R.color.green_500
        );

        swipeRefreshLayout.setOnRefreshListener(() -> {
            if (isSearching) {
                performSearch(currentSearchQuery);
            } else {
                loadData();
            }
        });
    }

    private void setupFab() {
        fabFilter.setOnClickListener(v -> {
            Animation scale = AnimationUtils.loadAnimation(this, R.anim.scale);
            v.startAnimation(scale);
            showFilterOptions();
        });
    }

    private void setupAnimations() {

        Animation slideDown = AnimationUtils.loadAnimation(this, R.anim.slide_down);
        appBarLayout.startAnimation(slideDown);


        Animation slideUp = AnimationUtils.loadAnimation(this, R.anim.slide_up);
        slideUp.setStartOffset(300);
        fabFilter.startAnimation(slideUp);
    }

    private void loadData() {
        if (specificPostId != -1) {
            viewModel.getShareHistoryWithPostForPost(specificPostId).observe(this, this::handleDataLoaded);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Post Share History");
            }
        } else {
            viewModel.getAllShareHistoryWithPost().observe(this, this::handleDataLoaded);
        }
    }

    private void performSearch(String query) {
        if (query.trim().isEmpty()) {
            loadData();
            return;
        }

        viewModel.searchShareHistoryWithPost(query).observe(this, shareHistories -> {
            handleDataLoaded(shareHistories);
            if (shareHistories == null || shareHistories.isEmpty()) {
                showEmptyState("No matching share history found for \"" + query + "\"");
            }
        });
    }

    private void handleDataLoaded(java.util.List<ShareHistoryWithPost> shareHistories) {
        swipeRefreshLayout.setRefreshing(false);

        if (shareHistories != null && !shareHistories.isEmpty()) {
            adapter.submitList(shareHistories);
            hideEmptyState();
            updateToolbarSubtitle(shareHistories.size());
        } else {
            adapter.submitList(null);
            if (isSearching) {
                showEmptyState("No matching share history found");
            } else {
                showEmptyState("No shares yet\nStart sharing your posts to see history here");
            }
            updateToolbarSubtitle(0);
        }
    }

    private void showEmptyState(String message) {
        tvEmptyState.setText(message);
        tvEmptyState.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);

        Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);
        tvEmptyState.startAnimation(fadeIn);
    }

    private void hideEmptyState() {
        tvEmptyState.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);
    }

    private void updateToolbarSubtitle(int count) {
        if (getSupportActionBar() != null) {
            if (count > 0) {
                String subtitle = count + " share" + (count != 1 ? "s" : "");
                getSupportActionBar().setSubtitle(subtitle);
            } else {
                getSupportActionBar().setSubtitle(null);
            }
        }
    }

    private void showFilterOptions() {
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Filter Options");

        String[] options = {"All Shares", "Successful Only", "Failed Only", "Email Shares", "SMS Shares", "Recent (Last 7 days)"};

        builder.setItems(options, (dialog, which) -> {
            switch (which) {
                case 0: // All Shares
                    loadData();
                    break;
                case 1: // Successful Only
                    filterByStatus(true);
                    break;
                case 2: // Failed Only
                    filterByStatus(false);
                    break;
                case 3: // Email Shares
                    filterByPlatform("Email");
                    break;
                case 4: // SMS Shares
                    filterByPlatform("SMS");
                    break;
                case 5: // Recent
                    filterByTimeRange(7);
                    break;
            }
        });

        builder.show();
    }

    private void filterByStatus(boolean successful) {
        Snackbar.make(coordinatorLayout,
                "Filtering by " + (successful ? "successful" : "failed") + " shares",
                Snackbar.LENGTH_SHORT).show();
    }

    private void filterByPlatform(String platform) {
        performSearch(platform);
        Snackbar.make(coordinatorLayout, "Filtering by " + platform + " shares", Snackbar.LENGTH_SHORT).show();
    }

    private void filterByTimeRange(int days) {
        Snackbar.make(coordinatorLayout, "Showing shares from last " + days + " days", Snackbar.LENGTH_SHORT).show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_share_history, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == android.R.id.home) {
            onBackPressed();
            return true;
        } else if (id == R.id.action_clear_history) {
            showClearHistoryDialog();
            return true;
        } else if (id == R.id.action_export) {
            exportShareHistory();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void showClearHistoryDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Clear Share History")
                .setMessage("Are you sure you want to clear all share history? This action cannot be undone.")
                .setPositiveButton("Clear", (dialog, which) -> {

                    Snackbar.make(coordinatorLayout, "Share history cleared", Snackbar.LENGTH_LONG)
                            .setAction("Undo", v -> {

                            })
                            .show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void exportShareHistory() {

        Snackbar.make(coordinatorLayout, "Export feature coming soon", Snackbar.LENGTH_SHORT).show();
    }


    @Override
    public void onItemClick(ShareHistoryWithPost item) {

        showShareDetailsDialog(item);
    }

    @Override
    public void onPostClick(Post post) {

        Intent intent = new Intent(this, PostEditorActivity.class);
        intent.putExtra("post_id", post.getId());
        startActivity(intent);
    }

    @Override
    public void onRetryShare(ShareHistoryWithPost item) {

        Snackbar.make(coordinatorLayout, "Retrying share...", Snackbar.LENGTH_SHORT).show();


        Intent intent = new Intent(this, ContactPickerActivity.class);
        intent.putExtra("post_id", item.post.getId());
        startActivity(intent);
    }

    private void showShareDetailsDialog(ShareHistoryWithPost item) {
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Share Details");

        StringBuilder details = new StringBuilder();
        details.append("Post: ").append(item.post.getTitle() != null ? item.post.getTitle() : "Untitled").append("\n\n");
        details.append("Shared with: ").append(item.shareHistory.getRecipientName()).append("\n");
        details.append("Contact: ").append(item.shareHistory.getRecipientContact()).append("\n");
        details.append("Platform: ").append(item.shareHistory.getPlatform()).append("\n");
        details.append("Status: ").append(item.shareHistory.isSuccessful() ? "Successful" : "Failed").append("\n");
        details.append("Time: ").append(item.shareHistory.getFormattedDate());

        builder.setMessage(details.toString());
        builder.setPositiveButton("View Post", (dialog, which) -> onPostClick(item.post));
        builder.setNegativeButton("Close", null);

        if (!item.shareHistory.isSuccessful()) {
            builder.setNeutralButton("Retry", (dialog, which) -> onRetryShare(item));
        }

        builder.show();
    }

    @Override
    public void onBackPressed() {
        if (searchView.isIconified() == false) {
            searchView.setIconified(true);
            searchView.onActionViewCollapsed();
        } else {
            super.onBackPressed();
        }
    }
}
