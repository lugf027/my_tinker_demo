package io.github.lugf027.mytinkerdemo.ui.transform;

import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.RecyclerView;
import io.github.lugf027.mytinkerdemo.databinding.ItemTransformBinding;

public class TransformViewHolder extends RecyclerView.ViewHolder {

    private final ItemTransformBinding mBinding;

    public TransformViewHolder(ItemTransformBinding binding) {
        super(binding.getRoot());
        mBinding = binding;
    }

    public void onBind(@NonNull TransformItemData item) {
        mBinding.textViewItemTransform.setText(item.title);
        mBinding.textViewItemTransformSubtitle.setText("subText 17:40:" + item.title);
        mBinding.imageViewItemTransform.setImageDrawable(
                ResourcesCompat.getDrawable(mBinding.imageViewItemTransform.getResources(), item.avatarResId, null));
    }
}