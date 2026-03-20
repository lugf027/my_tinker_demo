package io.github.lugf027.mytinkerdemo.ui.transform;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import io.github.lugf027.mytinkerdemo.databinding.ItemTransformBinding;

public class TransformAdapter extends ListAdapter<TransformItemData, TransformViewHolder> {

    protected TransformAdapter() {
        super(new DiffUtil.ItemCallback<TransformItemData>() {
            @Override
            public boolean areItemsTheSame(@NonNull TransformItemData oldItem, @NonNull TransformItemData newItem) {
                return oldItem.isItemTheSame(newItem);
            }

            @Override
            public boolean areContentsTheSame(@NonNull TransformItemData oldItem, @NonNull TransformItemData newItem) {
                return oldItem.isContentTheSame(newItem);
            }
        });
    }

    @NonNull
    @Override
    public TransformViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTransformBinding binding = ItemTransformBinding.inflate(LayoutInflater.from(parent.getContext()));
        return new TransformViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull TransformViewHolder holder, int position) {
        holder.onBind(getItem(position));
    }
}
