package io.github.lugf027.mytinkerdemo.ui.transform;

import androidx.annotation.NonNull;

public class TransformItemData {

    public String itemId;
    public String title;
    public Integer avatarResId;

    public TransformItemData(@NonNull String itemId, @NonNull String title, Integer avatarResId) {
        this.itemId = itemId;
        this.title = title;
        this.avatarResId = avatarResId;
    }

    public boolean isItemTheSame(TransformItemData other) {
        if (other == null) {
            return false;
        }
        return itemId.equals(other.itemId);
    }

    public boolean isContentTheSame(TransformItemData other) {
        if (other == null) {
            return false;
        }
        return title.equals(other.title) &&
                avatarResId.equals(other.avatarResId);
    }
}
