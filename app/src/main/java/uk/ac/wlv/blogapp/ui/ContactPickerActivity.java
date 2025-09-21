package uk.ac.wlv.blogapp.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import uk.ac.wlv.blogapp.R;
import uk.ac.wlv.blogapp.adapter.ContactAdapter;
import uk.ac.wlv.blogapp.data.model.Contact;
import uk.ac.wlv.blogapp.data.model.Post;
import uk.ac.wlv.blogapp.data.model.ShareHistory;
import uk.ac.wlv.blogapp.utils.ContactUtils;
import uk.ac.wlv.blogapp.viewmodel.PostViewModel;
import uk.ac.wlv.blogapp.viewmodel.ShareViewModel;

public class ContactPickerActivity extends AppCompatActivity implements ContactAdapter.OnContactClickListener {
    private static final int PERMISSIONS_REQUEST_READ_CONTACTS = 100;

    private RecyclerView recyclerView;
    private ContactAdapter adapter;
    private List<Contact> contacts = new ArrayList<>();
    private SearchView searchView;
    private Toolbar toolbar;
    private Post post;
    private ShareViewModel shareViewModel;
    private PostViewModel postViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contact_picker);

        // Get post from intent
        long postId = getIntent().getLongExtra("post_id", -1);
        if (postId == -1) {
            Toast.makeText(this, "Error: No post selected", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Set up toolbar
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle("Share with Contact");

        // Initialize views
        recyclerView = findViewById(R.id.recyclerView);
        searchView = findViewById(R.id.searchView);

        // Set up RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ContactAdapter(contacts, this);
        recyclerView.setAdapter(adapter);

        // Set up ViewModels
        shareViewModel = new ViewModelProvider(this).get(ShareViewModel.class);
        postViewModel = new ViewModelProvider(this).get(PostViewModel.class);

        // Get post data
        postViewModel.getPostById(postId).observe(this, loadedPost -> {
            if (loadedPost != null) {
                post = loadedPost;
            } else {
                Toast.makeText(this, "Error: Post not found", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        // Set up search
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filterContacts(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterContacts(newText);
                return true;
            }
        });

        // Check for permissions
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_CONTACTS}, PERMISSIONS_REQUEST_READ_CONTACTS);
        } else {
            loadContacts();
        }
    }

    private void loadContacts() {
        contacts.clear();
        contacts.addAll(ContactUtils.getContacts(this));
        adapter.notifyDataSetChanged();
    }

    private void filterContacts(String query) {
        if (query.isEmpty()) {
            adapter.updateContacts(contacts);
        } else {
            List<Contact> filteredContacts = new ArrayList<>();
            for (Contact contact : contacts) {
                if (contact.getName().toLowerCase().contains(query.toLowerCase()) ||
                        (contact.getPhoneNumber() != null && contact.getPhoneNumber().contains(query)) ||
                        (contact.getEmail() != null && contact.getEmail().toLowerCase().contains(query.toLowerCase()))) {
                    filteredContacts.add(contact);
                }
            }
            adapter.updateContacts(filteredContacts);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSIONS_REQUEST_READ_CONTACTS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadContacts();
            } else {
                Toast.makeText(this, "Permission denied. Cannot access contacts.", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    @Override
    public void onContactClick(Contact contact) {
        shareWithContact(contact);
    }

    private void shareWithContact(Contact contact) {
        if (post == null) {
            Toast.makeText(this, "Error: Post not available", Toast.LENGTH_SHORT).show();
            return;
        }

        // Determine best way to share based on available contact info
        Intent shareIntent;
        String platform;

        if (contact.getEmail() != null && !contact.getEmail().isEmpty()) {
            // Share via email
            shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("message/rfc822");
            shareIntent.putExtra(Intent.EXTRA_EMAIL, new String[]{contact.getEmail()});
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Shared Post: " + (post.getTitle() != null ? post.getTitle() : ""));
            shareIntent.putExtra(Intent.EXTRA_TEXT, post.getContent());
            platform = "Email";
        } else if (contact.getPhoneNumber() != null && !contact.getPhoneNumber().isEmpty()) {
            // Share via SMS
            shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra("address", contact.getPhoneNumber());
            shareIntent.putExtra(Intent.EXTRA_TEXT, (post.getTitle() != null ? post.getTitle() + "\n\n" : "") + post.getContent());
            platform = "SMS";
        } else {
            Toast.makeText(this, "No contact method available for " + contact.getName(), Toast.LENGTH_SHORT).show();
            return;
        }

        // Add image if present
        if (post.getImagePath() != null && !post.getImagePath().isEmpty()) {
            try {
                if (post.getImagePath().startsWith("http")) {
                    // Remote image - just include URL in text
                    String text = shareIntent.getStringExtra(Intent.EXTRA_TEXT);
                    shareIntent.putExtra(Intent.EXTRA_TEXT, text + "\n\nImage: " + post.getImagePath());
                } else {
                    // Local image - attach file
                    java.io.File imageFile = new java.io.File(post.getImagePath());
                    android.net.Uri imageUri = androidx.core.content.FileProvider.getUriForFile(
                            this,
                            "uk.ac.wlv.blogapp.fileprovider",
                            imageFile
                    );
                    shareIntent.putExtra(Intent.EXTRA_STREAM, imageUri);
                    shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                }
            } catch (Exception e) {
                e.printStackTrace();
                // Continue without image if there's an error
            }
        }

        // Record share in history
        ShareHistory shareHistory = new ShareHistory();
        shareHistory.setPostId(post.getId());
        shareHistory.setRecipientName(contact.getName());
        shareHistory.setRecipientContact(contact.getEmail() != null ? contact.getEmail() : contact.getPhoneNumber());
        shareHistory.setPlatform(platform);
        shareHistory.setSuccessful(true);
        shareViewModel.addShareRecord(shareHistory);

        // Show chooser and share
        try {
            startActivity(Intent.createChooser(shareIntent, "Share Post with " + contact.getName()));
            Toast.makeText(this, "Sharing with " + contact.getName(), Toast.LENGTH_SHORT).show();
            finish();
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, "No app available to handle this share", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
