package uk.ac.wlv.blogapp.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.facebook.shimmer.ShimmerFrameLayout;

import uk.ac.wlv.blogapp.R;
import uk.ac.wlv.blogapp.data.model.Post;
import uk.ac.wlv.blogapp.viewmodel.ShareViewModel;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

public class PostAdapter extends ListAdapter<Post, PostAdapter.PostViewHolder> {
    private OnPostClickListener listener;
    private boolean selectionMode = false;
    private Set<Post> selectedPosts = new HashSet<>();

    public interface OnPostClickListener {
        void onPostClick(Post post);
        void onPostLongClick(Post post);
        void onPostShareClick(Post post);
        void onSelectionModeChanged(boolean isSelectionMode);
        void onSelectionChanged(int selectedCount);
    }

    public PostAdapter(OnPostClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<Post> DIFF_CALLBACK = new DiffUtil.ItemCallback<Post>() {
        @Override
        public boolean areItemsTheSame(@NonNull Post oldItem, @NonNull Post newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Post oldItem, @NonNull Post newItem) {
            return oldItem.getTitle().equals(newItem.getTitle()) &&
                    oldItem.getContent().equals(newItem.getContent()) &&
                    oldItem.getTimestamp() == newItem.getTimestamp() &&
                    oldItem.isUploaded() == newItem.isUploaded();
        }
    };

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_post, parent, false);
        return new PostViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        Post currentPost = getItem(position);

        // Apply fade-in animation
        Animation fadeIn = AnimationUtils.loadAnimation(holder.itemView.getContext(), R.anim.fade_in);
        holder.itemView.startAnimation(fadeIn);

        // Bind data
        holder.tvTitle.setText(currentPost.getTitle());
        holder.tvContent.setText(currentPost.getContent());
        holder.tvTimestamp.setText(currentPost.getFormattedDate());

        // Set upload status
        if (currentPost.isUploaded()) {
            holder.tvUploadStatus.setText("Uploaded");
            holder.tvUploadStatus.setTextColor(holder.itemView.getContext().getResources().getColor(android.R.color.holo_green_dark));
        } else {
            holder.tvUploadStatus.setText("Not uploaded");
            holder.tvUploadStatus.setTextColor(holder.itemView.getContext().getResources().getColor(android.R.color.holo_red_light));
        }

        // Show share count
        ShareViewModel shareViewModel = new ViewModelProvider((FragmentActivity) holder.itemView.getContext()).get(ShareViewModel.class);
        int shareCount = shareViewModel.getShareCountForPost(currentPost.getId());
        if (shareCount > 0) {
            holder.tvShareCount.setVisibility(View.VISIBLE);
            holder.tvShareCount.setText("Shared " + shareCount + " times");
        } else {
            holder.tvShareCount.setVisibility(View.GONE);
        }

        // Handle image
        if (currentPost.getImagePath() != null && !currentPost.getImagePath().isEmpty()) {
            holder.ivThumbnail.setVisibility(View.VISIBLE);
            holder.shimmerImage.setVisibility(View.VISIBLE);
            holder.shimmerImage.startShimmer();

            Glide.with(holder.itemView.getContext())
                    .load(currentPost.getImagePath().startsWith("http") ? currentPost.getImagePath() : new File(currentPost.getImagePath()))
                    .centerCrop()
                    .listener(new com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable>() {
                        @Override
                        public boolean onLoadFailed(@androidx.annotation.Nullable com.bumptech.glide.load.engine.GlideException e, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, boolean isFirstResource) {
                            holder.shimmerImage.stopShimmer();
                            holder.shimmerImage.setVisibility(View.GONE);
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(android.graphics.drawable.Drawable resource, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, com.bumptech.glide.load.DataSource dataSource, boolean isFirstResource) {
                            holder.shimmerImage.stopShimmer();
                            holder.shimmerImage.setVisibility(View.GONE);
                            return false;
                        }
                    })
                    .into(holder.ivThumbnail);
        } else {
            holder.ivThumbnail.setVisibility(View.GONE);
            holder.shimmerImage.setVisibility(View.GONE);
        }

        // Update visual feedback for selection
        holder.cardView.setCardBackgroundColor(
                selectedPosts.contains(currentPost) ?
                        holder.itemView.getContext().getResources().getColor(R.color.teal_200) :
                        holder.itemView.getContext().getResources().getColor(android.R.color.white)
        );

        // Set share button click listener with scale animation
        holder.ivShare.setOnClickListener(v -> {
            Animation scale = AnimationUtils.loadAnimation(holder.itemView.getContext(), R.anim.scale);
            v.startAnimation(scale);
            if (listener != null && !selectionMode) {
                listener.onPostShareClick(currentPost);
            }
        });
    }

    public void setSelectionMode(boolean selectionMode) {
        this.selectionMode = selectionMode;
        if (!selectionMode) {
            selectedPosts.clear();
        }
        if (listener != null) {
            listener.onSelectionModeChanged(selectionMode);
            listener.onSelectionChanged(selectedPosts.size());
        }
        notifyDataSetChanged();
    }

    public boolean isSelectionMode() {
        return selectionMode;
    }

    public Set<Post> getSelectedPosts() {
        return selectedPosts;
    }

    public void toggleSelection(Post post) {
        if (selectedPosts.contains(post)) {
            selectedPosts.remove(post);
        } else {
            selectedPosts.add(post);
        }
        if (listener != null) {
            listener.onSelectionChanged(selectedPosts.size());
        }
        if (selectedPosts.isEmpty()) {
            setSelectionMode(false);
        }
        notifyDataSetChanged();
    }

    class PostViewHolder extends RecyclerView.ViewHolder {
        private TextView tvTitle;
        private TextView tvContent;
        private TextView tvTimestamp;
        private TextView tvUploadStatus;
        private TextView tvShareCount;
        private ImageView ivThumbnail;
        private com.google.android.material.button.MaterialButton ivShare;
        private CardView cardView;
        private ShimmerFrameLayout shimmerImage;

        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvContent = itemView.findViewById(R.id.tvContent);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
            tvUploadStatus = itemView.findViewById(R.id.tvUploadStatus);
            tvShareCount = itemView.findViewById(R.id.tvShareCount);
            ivThumbnail = itemView.findViewById(R.id.ivThumbnail);
            ivShare = itemView.findViewById(R.id.ivShare);
            cardView = itemView.findViewById(R.id.cardView);
            shimmerImage = itemView.findViewById(R.id.shimmerImage);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    Post post = getItem(position);
                    if (selectionMode) {
                        toggleSelection(post);
                        if (listener != null) {
                            listener.onPostClick(post);
                        }
                    } else {
                        if (listener != null) {
                            listener.onPostClick(post);
                        }
                    }
                }
            });

            itemView.setOnLongClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    Post post = getItem(position);
                    if (!selectionMode) {
                        setSelectionMode(true);
                        toggleSelection(post);
                        if (listener != null) {
                            listener.onPostLongClick(post);
                        }
                        return true;
                    }
                }
                return false;
            });
        }
    }
}
