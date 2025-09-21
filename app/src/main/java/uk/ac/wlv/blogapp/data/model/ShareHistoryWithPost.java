package uk.ac.wlv.blogapp.data.model;

import androidx.room.Embedded;
import androidx.room.Relation;

public class ShareHistoryWithPost {
    @Embedded
    public ShareHistory shareHistory;

    @Relation(
            parentColumn = "postId",
            entityColumn = "id"
    )
    public Post post;
}