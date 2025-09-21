package uk.ac.wlv.blogapp.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.material.chip.Chip;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import uk.ac.wlv.blogapp.R;
import uk.ac.wlv.blogapp.data.model.Post;
import uk.ac.wlv.blogapp.data.model.ShareHistory;
import uk.ac.wlv.blogapp.data.model.ShareHistoryWithPost;

public class ShareHistoryAdapter extends ListAdapter<ShareHistoryWithPost, ShareHistoryAdapter.ShareHistoryViewHolder> {

    private OnShareHistoryClickListener listener;
    private Context context;

    public interface OnShareHistoryClickListener {
        void onItemClick(ShareHistoryWithPost item);
        void onPostClick(Post post);
        void onRetryShare(ShareHistoryWithPost item);
    }

    public ShareHistoryAdapter(Context context) {
        super(DIFF_CALLBACK);
        this.context = context;
    }

    public void setOnShareHistoryClickListener(OnShareHistoryClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ShareHistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_share_history_enhanced, parent, false);
        return new ShareHistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ShareHistoryViewHolder holder, int position) {
        ShareHistoryWithPost current = getItem(position);
        holder.bind(current, position);
    }

    private static final DiffUtil.ItemCallback<ShareHistoryWithPost> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<ShareHistoryWithPost>() {
                @Override
                public boolean areItemsTheSame(@NonNull ShareHistoryWithPost oldItem, @NonNull ShareHistoryWithPost newItem) {
                    return oldItem.shareHistory.getId() == newItem.shareHistory.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull ShareHistoryWithPost oldItem, @NonNull ShareHistoryWithPost newItem) {
                    return oldItem.shareHistory.equals(newItem.shareHistory) &&
                            oldItem.post.equals(newItem.post);
                }
            };

    class ShareHistoryViewHolder extends RecyclerView.ViewHolder {
        private CardView cardView;
        private ImageView ivPostThumbnail;
        private ImageView ivPlatformIcon;
        private TextView tvPostTitle;
        private TextView tvPostPreview;
        private TextView tvRecipientName;
        private TextView tvRecipientContact;
        private TextView tvTimestamp;
        private TextView tvRelativeTime;
        private Chip chipPlatform;
        private Chip chipStatus;
        private View statusIndicator;
        private ShimmerFrameLayout shimmerImage;
        private View dividerLine;

        public ShareHistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            initViews();
            setupClickListeners();
        }

        private void initViews() {
            cardView = itemView.findViewById(R.id.cardView);
            ivPostThumbnail = itemView.findViewById(R.id.ivPostThumbnail);
            ivPlatformIcon = itemView.findViewById(R.id.ivPlatformIcon);
            tvPostTitle = itemView.findViewById(R.id.tvPostTitle);
            tvPostPreview = itemView.findViewById(R.id.tvPostPreview);
            tvRecipientName = itemView.findViewById(R.id.tvRecipientName);
            tvRecipientContact = itemView.findViewById(R.id.tvRecipientContact);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
            tvRelativeTime = itemView.findViewById(R.id.tvRelativeTime);
            chipPlatform = itemView.findViewById(R.id.chipPlatform);
            chipStatus = itemView.findViewById(R.id.chipStatus);
            statusIndicator = itemView.findViewById(R.id.statusIndicator);
            shimmerImage = itemView.findViewById(R.id.shimmerImage);
            dividerLine = itemView.findViewById(R.id.dividerLine);
        }

        private void setupClickListeners() {
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onItemClick(getItem(position));
                    }
                }
            });

            ivPostThumbnail.setOnClickListener(v -> {
                if (listener != null) {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onPostClick(getItem(position).post);
                    }
                }
            });

            chipStatus.setOnClickListener(v -> {
                if (listener != null) {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        ShareHistoryWithPost item = getItem(position);
                        if (!item.shareHistory.isSuccessful()) {
                            listener.onRetryShare(item);
                        }
                    }
                }
            });
        }

        public void bind(ShareHistoryWithPost item, int position) {
            ShareHistory shareHistory = item.shareHistory;
            Post post = item.post;

            // Apply staggered animation
            Animation slideIn = AnimationUtils.loadAnimation(context, R.anim.slide_in_right);
            slideIn.setStartOffset(position * 50L); // Stagger animation
            itemView.startAnimation(slideIn);

            // Bind post data
            bindPostData(post);

            // Bind share history data
            bindShareHistoryData(shareHistory);

            // Bind recipient information with enhanced display
            bindRecipientData(shareHistory);

            // Bind platform and status
            bindPlatformAndStatus(shareHistory);

            // Bind timestamp
            bindTimestamp(shareHistory);
        }

        private void bindPostData(Post post) {
            // Post title with fallback
            String title = post.getTitle();
            if (title == null || title.trim().isEmpty()) {
                title = "Untitled Post";
            }
            tvPostTitle.setText(title);

            // Post content preview (first 100 characters)
            String content = post.getContent();
            if (content != null && content.length() > 100) {
                content = content.substring(0, 100) + "...";
            }
            tvPostPreview.setText(content != null ? content : "No content");

            // Post thumbnail
            loadPostThumbnail(post);
        }

        private void loadPostThumbnail(Post post) {
            if (post.getImagePath() != null && !post.getImagePath().isEmpty()) {
                ivPostThumbnail.setVisibility(View.VISIBLE);
                shimmerImage.setVisibility(View.VISIBLE);
                shimmerImage.startShimmer();

                Glide.with(context)
                        .load(post.getImagePath().startsWith("http") ?
                                post.getImagePath() : new File(post.getImagePath()))
                        .transform(new CircleCrop())
                        .placeholder(R.drawable.ic_image_placeholder)
                        .error(R.drawable.ic_image_error)
                        .listener(new com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable>() {
                            @Override
                            public boolean onLoadFailed(@androidx.annotation.Nullable com.bumptech.glide.load.engine.GlideException e,
                                                        Object model,
                                                        com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target,
                                                        boolean isFirstResource) {
                                shimmerImage.stopShimmer();
                                shimmerImage.setVisibility(View.GONE);
                                return false;
                            }

                            @Override
                            public boolean onResourceReady(android.graphics.drawable.Drawable resource,
                                                           Object model,
                                                           com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target,
                                                           com.bumptech.glide.load.DataSource dataSource,
                                                           boolean isFirstResource) {
                                shimmerImage.stopShimmer();
                                shimmerImage.setVisibility(View.GONE);
                                return false;
                            }
                        })
                        .into(ivPostThumbnail);
            } else {
                ivPostThumbnail.setVisibility(View.GONE);
                shimmerImage.setVisibility(View.GONE);
                // Show default post icon
                ivPostThumbnail.setImageResource(R.drawable.ic_post_default);
                ivPostThumbnail.setVisibility(View.VISIBLE);
            }
        }

        private void bindShareHistoryData(ShareHistory shareHistory) {

        }

        private void bindRecipientData(ShareHistory shareHistory) {
            String recipientName = shareHistory.getRecipientName();
            String recipientContact = shareHistory.getRecipientContact();

            // Display recipient name
            if (recipientName != null && !recipientName.trim().isEmpty()) {
                tvRecipientName.setText(recipientName);
                tvRecipientName.setVisibility(View.VISIBLE);
            } else {
                tvRecipientName.setText("Unknown Contact");
                tvRecipientName.setVisibility(View.VISIBLE);
            }

            // Display recipient contact (email or phone) with enhanced formatting
            if (recipientContact != null && !recipientContact.trim().isEmpty()) {
                String formattedContact = formatRecipientContact(recipientContact);
                tvRecipientContact.setText(formattedContact);
                tvRecipientContact.setVisibility(View.VISIBLE);


                if (isEmail(recipientContact)) {
                    tvRecipientContact.setCompoundDrawablesWithIntrinsicBounds(
                            R.drawable.ic_email_small, 0, 0, 0);
                } else if (isPhoneNumber(recipientContact)) {
                    tvRecipientContact.setCompoundDrawablesWithIntrinsicBounds(
                            R.drawable.ic_phone_small, 0, 0, 0);
                } else {
                    tvRecipientContact.setCompoundDrawablesWithIntrinsicBounds(
                            R.drawable.ic_contact_small, 0, 0, 0);
                }
            } else {
                tvRecipientContact.setText("No contact info");
                tvRecipientContact.setVisibility(View.VISIBLE);
                tvRecipientContact.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
            }
        }

        private String formatRecipientContact(String contact) {
            if (isEmail(contact)) {
                return contact;
            } else if (isPhoneNumber(contact)) {
                return formatPhoneNumber(contact);
            }
            return contact;
        }

        private boolean isEmail(String contact) {
            return contact != null && contact.contains("@") && contact.contains(".");
        }

        private boolean isPhoneNumber(String contact) {
            return contact != null && contact.replaceAll("[^0-9]", "").length() >= 10;
        }

        private String formatPhoneNumber(String phoneNumber) {
            // Remove all non-numeric characters
            String cleaned = phoneNumber.replaceAll("[^0-9]", "");

            // Format based on length
            if (cleaned.length() == 10) {
                return String.format("(%s) %s-%s",
                        cleaned.substring(0, 3),
                        cleaned.substring(3, 6),
                        cleaned.substring(6));
            } else if (cleaned.length() == 11 && cleaned.startsWith("1")) {
                return String.format("+1 (%s) %s-%s",
                        cleaned.substring(1, 4),
                        cleaned.substring(4, 7),
                        cleaned.substring(7));
            }
            return phoneNumber; // Return original if can't format
        }

        private void bindPlatformAndStatus(ShareHistory shareHistory) {
            // Platform chip
            String platform = shareHistory.getPlatform();
            chipPlatform.setText(platform != null ? platform : "Unknown");

            // Set platform icon
            setPlatformIcon(platform);

            // Status chip and indicator
            if (shareHistory.isSuccessful()) {
                chipStatus.setText("Sent");
                chipStatus.setChipBackgroundColorResource(R.color.success_green);
                chipStatus.setTextColor(context.getResources().getColor(android.R.color.white));
                chipStatus.setChipIcon(context.getResources().getDrawable(R.drawable.ic_check_circle));
                statusIndicator.setBackgroundResource(R.color.success_green);
            } else {
                chipStatus.setText("Failed - Tap to retry");
                chipStatus.setChipBackgroundColorResource(R.color.error_red);
                chipStatus.setTextColor(context.getResources().getColor(android.R.color.white));
                chipStatus.setChipIcon(context.getResources().getDrawable(R.drawable.ic_error_circle));
                statusIndicator.setBackgroundResource(R.color.error_red);
                chipStatus.setClickable(true);
            }
        }

        private void setPlatformIcon(String platform) {
            int iconRes = R.drawable.ic_share_default;

            if (platform != null) {
                switch (platform.toLowerCase()) {
                    case "email":
                        iconRes = R.drawable.ic_email;
                        chipPlatform.setChipBackgroundColorResource(R.color.email_blue);
                        break;
                    case "sms":
                        iconRes = R.drawable.ic_sms;
                        chipPlatform.setChipBackgroundColorResource(R.color.sms_green);
                        break;
                    case "whatsapp":
                        iconRes = R.drawable.ic_whatsapp;
                        chipPlatform.setChipBackgroundColorResource(R.color.whatsapp_green);
                        break;
                    case "system intent":
                        iconRes = R.drawable.ic_share;
                        chipPlatform.setChipBackgroundColorResource(R.color.system_blue);
                        break;
                    default:
                        chipPlatform.setChipBackgroundColorResource(R.color.default_gray);
                        break;
                }
            }

            ivPlatformIcon.setImageResource(iconRes);
            chipPlatform.setChipIcon(context.getResources().getDrawable(iconRes));
        }

        private void bindTimestamp(ShareHistory shareHistory) {
            long timestamp = shareHistory.getTimestamp();

            // Formatted timestamp
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault());
            tvTimestamp.setText(sdf.format(new Date(timestamp)));

            // Relative time
            String relativeTime = getRelativeTime(timestamp);
            tvRelativeTime.setText(relativeTime);
        }

        private String getRelativeTime(long timestamp) {
            long now = System.currentTimeMillis();
            long diff = now - timestamp;

            if (diff < 60000) { // Less than 1 minute
                return "Just now";
            } else if (diff < 3600000) { // Less than 1 hour
                long minutes = diff / 60000;
                return minutes + " min ago";
            } else if (diff < 86400000) { // Less than 1 day
                long hours = diff / 3600000;
                return hours + " hour" + (hours > 1 ? "s" : "") + " ago";
            } else if (diff < 604800000) { // Less than 1 week
                long days = diff / 86400000;
                return days + " day" + (days > 1 ? "s" : "") + " ago";
            } else {
                SimpleDateFormat sdf = new SimpleDateFormat("MMM dd", Locale.getDefault());
                return sdf.format(new Date(timestamp));
            }
        }
    }
}
