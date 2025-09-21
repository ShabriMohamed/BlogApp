package uk.ac.wlv.blogapp.ui;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ShareCompat;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import uk.ac.wlv.blogapp.R;
import uk.ac.wlv.blogapp.data.model.Post;
import uk.ac.wlv.blogapp.data.model.ShareHistory;
import uk.ac.wlv.blogapp.utils.SessionManager;
import uk.ac.wlv.blogapp.viewmodel.PostViewModel;
import uk.ac.wlv.blogapp.viewmodel.ShareViewModel;
import androidx.appcompat.app.AlertDialog;

public class PostEditorActivity extends AppCompatActivity {
    private static final int REQUEST_IMAGE_CAPTURE = 1;
    private static final int REQUEST_PICK_IMAGE = 2;

    private PostViewModel viewModel;
    private TextInputEditText etTitle, etContent;
    private ImageView ivImage;
    private MaterialButton btnCamera, btnGallery, btnShare, btnSave, btnRemoveImage;
    private ProgressBar progressBar;
    private com.google.android.material.appbar.MaterialToolbar toolbar;
    private ShimmerFrameLayout shimmerImage;

    private String currentPhotoPath;
    private Post currentPost;
    private boolean isEditing = false;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_post_editor);

        // Check if user is logged in
        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn() || sessionManager.getUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // Initialize views
        toolbar = findViewById(R.id.toolbar);
        etTitle = findViewById(R.id.etTitle);
        etContent = findViewById(R.id.etContent);
        ivImage = findViewById(R.id.ivImage);
        btnCamera = findViewById(R.id.btnCamera);
        btnGallery = findViewById(R.id.btnGallery);
        btnShare = findViewById(R.id.btnShare);
        btnSave = findViewById(R.id.btnSave);
        btnRemoveImage = findViewById(R.id.btnRemoveImage);
        progressBar = findViewById(R.id.progressBar);
        shimmerImage = findViewById(R.id.shimmerImage);

        // Apply fade-in animation to layout
        View rootView = findViewById(android.R.id.content);
        Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);
        rootView.startAnimation(fadeIn);

        // Set up toolbar
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        // Set up ViewModel
        viewModel = new ViewModelProvider(this).get(PostViewModel.class);

        // Check if editing existing post
        long postId = getIntent().getLongExtra("post_id", -1);
        if (postId != -1) {
            isEditing = true;
            getSupportActionBar().setTitle("Edit Post");

            // Load post data
            viewModel.getPostById(postId).observe(this, post -> {
                if (post != null) {
                    currentPost = post;
                    etTitle.setText(post.getTitle());
                    etContent.setText(post.getContent());

                    if (post.getImagePath() != null && !post.getImagePath().isEmpty()) {
                        currentPhotoPath = post.getImagePath();
                        ivImage.setVisibility(View.VISIBLE);
                        btnRemoveImage.setVisibility(View.VISIBLE);
                        shimmerImage.setVisibility(View.VISIBLE);
                        shimmerImage.startShimmer();

                        Glide.with(this)
                                .load(post.getImagePath().startsWith("http") ? post.getImagePath() : new File(post.getImagePath()))
                                .centerCrop()
                                .listener(new com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable>() {
                                    @Override
                                    public boolean onLoadFailed(@Nullable com.bumptech.glide.load.engine.GlideException e, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, boolean isFirstResource) {
                                        shimmerImage.stopShimmer();
                                        shimmerImage.setVisibility(View.GONE);
                                        return false;
                                    }

                                    @Override
                                    public boolean onResourceReady(android.graphics.drawable.Drawable resource, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, com.bumptech.glide.load.DataSource dataSource, boolean isFirstResource) {
                                        shimmerImage.stopShimmer();
                                        shimmerImage.setVisibility(View.GONE);
                                        return false;
                                    }
                                })
                                .into(ivImage);
                    }
                }
            });
        } else {
            getSupportActionBar().setTitle("New Post");
        }

        // Set up button click listeners with scale animation
        View.OnClickListener scaleClickListener = v -> {
            Animation scale = AnimationUtils.loadAnimation(this, R.anim.scale);
            v.startAnimation(scale);
            if (v.getId() == R.id.btnCamera) {
                dispatchTakePictureIntent();
            } else if (v.getId() == R.id.btnGallery) {
                openGallery();
            } else if (v.getId() == R.id.btnShare) {
                sharePost();
            } else if (v.getId() == R.id.btnSave) {
                savePost();
            } else if (v.getId() == R.id.btnRemoveImage) {
                removeImage();
            }
        };

        btnCamera.setOnClickListener(scaleClickListener);
        btnGallery.setOnClickListener(scaleClickListener);
        btnShare.setOnClickListener(scaleClickListener);
        btnSave.setOnClickListener(scaleClickListener);
        btnRemoveImage.setOnClickListener(scaleClickListener);
    }

    private void dispatchTakePictureIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            File photoFile = null;
            try {
                photoFile = createImageFile();
            } catch (IOException ex) {
                Toast.makeText(this, "Error creating image file", Toast.LENGTH_SHORT).show();
            }

            if (photoFile != null) {
                Uri photoURI = FileProvider.getUriForFile(this,
                        "uk.ac.wlv.blogapp.fileprovider",
                        photoFile);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI);
                startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
            }
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(
                imageFileName,
                ".jpg",
                storageDir
        );

        currentPhotoPath = image.getAbsolutePath();
        return image;
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, REQUEST_PICK_IMAGE);
    }

    private void removeImage() {
        currentPhotoPath = null;
        ivImage.setVisibility(View.GONE);
        btnRemoveImage.setVisibility(View.GONE);
        shimmerImage.setVisibility(View.GONE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK) {
            if (requestCode == REQUEST_IMAGE_CAPTURE) {
                ivImage.setVisibility(View.VISIBLE);
                btnRemoveImage.setVisibility(View.VISIBLE);
                shimmerImage.setVisibility(View.VISIBLE);
                shimmerImage.startShimmer();

                Glide.with(this)
                        .load(new File(currentPhotoPath))
                        .centerCrop()
                        .listener(new com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable>() {
                            @Override
                            public boolean onLoadFailed(@Nullable com.bumptech.glide.load.engine.GlideException e, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, boolean isFirstResource) {
                                shimmerImage.stopShimmer();
                                shimmerImage.setVisibility(View.GONE);
                                return false;
                            }

                            @Override
                            public boolean onResourceReady(android.graphics.drawable.Drawable resource, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, com.bumptech.glide.load.DataSource dataSource, boolean isFirstResource) {
                                shimmerImage.stopShimmer();
                                shimmerImage.setVisibility(View.GONE);
                                return false;
                            }
                        })
                        .into(ivImage);
            } else if (requestCode == REQUEST_PICK_IMAGE && data != null) {
                Uri selectedImage = data.getData();
                currentPhotoPath = getRealPathFromURI(selectedImage);
                if (currentPhotoPath != null) {
                    ivImage.setVisibility(View.VISIBLE);
                    btnRemoveImage.setVisibility(View.VISIBLE);
                    shimmerImage.setVisibility(View.VISIBLE);
                    shimmerImage.startShimmer();

                    Glide.with(this)
                            .load(new File(currentPhotoPath))
                            .centerCrop()
                            .listener(new com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable>() {
                                @Override
                                public boolean onLoadFailed(@Nullable com.bumptech.glide.load.engine.GlideException e, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, boolean isFirstResource) {
                                    shimmerImage.stopShimmer();
                                    shimmerImage.setVisibility(View.GONE);
                                    return false;
                                }

                                @Override
                                public boolean onResourceReady(android.graphics.drawable.Drawable resource, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, com.bumptech.glide.load.DataSource dataSource, boolean isFirstResource) {
                                    shimmerImage.stopShimmer();
                                    shimmerImage.setVisibility(View.GONE);
                                    return false;
                                }
                            })
                            .into(ivImage);
                } else {
                    Toast.makeText(this, "Unable to access selected image", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private String getRealPathFromURI(Uri contentUri) {
        String[] proj = {MediaStore.Images.Media.DATA};
        Cursor cursor = getContentResolver().query(contentUri, proj, null, null, null);
        if (cursor == null) return null;

        int column_index = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);
        cursor.moveToFirst();
        String path = cursor.getString(column_index);
        cursor.close();
        return path;
    }

    private void savePost() {
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();

        if (content.isEmpty()) {
            Toast.makeText(this, "Content cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        if (isEditing && currentPost != null) {
            currentPost.setTitle(title);
            currentPost.setContent(content);
            currentPost.setImagePath(currentPhotoPath);
            currentPost.setTimestamp(System.currentTimeMillis());

            viewModel.update(currentPost);
            Toast.makeText(this, "Post updated", Toast.LENGTH_SHORT).show();
        } else {
            Post newPost = new Post();
            newPost.setTitle(title);
            newPost.setContent(content);
            newPost.setImagePath(currentPhotoPath);
            newPost.setTimestamp(System.currentTimeMillis());

            if (sessionManager.getUser() != null) {
                newPost.setUserId(sessionManager.getUser().getUserId());
            }

            viewModel.insert(newPost);
            Toast.makeText(this, "Post saved", Toast.LENGTH_SHORT).show();
        }

        progressBar.setVisibility(View.GONE);
        finish();
    }

    private void sharePost() {
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();

        if (content.isEmpty()) {
            Toast.makeText(this, "Content cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isEditing) {
            savePost();
        }

        new AlertDialog.Builder(this)
                .setTitle("Share Options")
                .setItems(new String[]{"Share with Contact", "Share via Apps"}, (dialog, which) -> {
                    if (which == 0) {
                        Intent intent = new Intent(PostEditorActivity.this, ContactPickerActivity.class);
                        intent.putExtra("post_id", currentPost.getId());
                        startActivity(intent);
                    } else {
                        shareViaSystemIntent(title, content);
                    }
                })
                .show();
    }

    private void shareViaSystemIntent(String title, String content) {
        ShareCompat.IntentBuilder builder = ShareCompat.IntentBuilder.from(this)
                .setSubject(title)
                .setText(content);

        if (currentPhotoPath != null && !currentPhotoPath.isEmpty()) {
            File imageFile = new File(currentPhotoPath);
            if (imageFile.exists() && imageFile.canRead()) {
                try {
                    Uri photoURI = FileProvider.getUriForFile(this,
                            "uk.ac.wlv.blogapp.fileprovider",
                            imageFile);
                    builder.setStream(photoURI)
                            .setType("image/*");
                } catch (IllegalArgumentException e) {
                    Toast.makeText(this, "Unable to share image: Invalid file path", Toast.LENGTH_SHORT).show();
                    builder.setType("text/plain");
                }
            } else {
                Toast.makeText(this, "Unable to share image: File not found", Toast.LENGTH_SHORT).show();
                builder.setType("text/plain");
            }
        } else {
            builder.setType("text/plain");
        }

        ShareHistory shareHistory = new ShareHistory();
        shareHistory.setPostId(currentPost.getId());
        shareHistory.setRecipientName("System Share");
        shareHistory.setRecipientContact("Various Apps");
        shareHistory.setPlatform("System Intent");
        shareHistory.setSuccessful(true);

        ShareViewModel shareViewModel = new ViewModelProvider(this).get(ShareViewModel.class);
        shareViewModel.addShareRecord(shareHistory);

        Intent shareIntent = builder.createChooserIntent();
        try {
            startActivity(shareIntent);
        } catch (Exception e) {
            Toast.makeText(this, "Error sharing post: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}