package io.github.lugf027.mytinkerdemo.ui.transform;

import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.RecyclerView;
import io.github.lugf027.mytinkerdemo.databinding.ItemTransformBinding;

public class TransformViewHolder extends RecyclerView.ViewHolder {

    private final ImageView imageView;
    private final TextView textView;

    public TransformViewHolder(ItemTransformBinding binding) {
        super(binding.getRoot());
        imageView = binding.imageViewItemTransform;
        textView = binding.textViewItemTransform;
    }

    public void onBind(@NonNull TransformItemData item) {
        textView.setText(item.title);
        imageView.setImageDrawable(ResourcesCompat.getDrawable(imageView.getResources(), item.avatarResId, null));
    }
}