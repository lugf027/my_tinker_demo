package io.github.lugf027.mytinkerdemo.ui.transform;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import io.github.lugf027.mytinkerdemo.R;

public class TransformViewModel extends ViewModel {

    private static final List<Integer> AVATAR_RES_IDS = Arrays.asList(
            R.drawable.avatar_1,
            R.drawable.avatar_2,
            R.drawable.avatar_3,
            R.drawable.avatar_4,
            R.drawable.avatar_5,
            R.drawable.avatar_6,
            R.drawable.avatar_7,
            R.drawable.avatar_8,
            R.drawable.avatar_9,
            R.drawable.avatar_10,
            R.drawable.avatar_11,
            R.drawable.avatar_12,
            R.drawable.avatar_13,
            R.drawable.avatar_14,
            R.drawable.avatar_15,
            R.drawable.avatar_16);

    private final MutableLiveData<List<TransformItemData>> mItems;

    public TransformViewModel() {
        mItems = new MutableLiveData<>();
        List<TransformItemData> items = new ArrayList<>();
        for (int i = 0; i < AVATAR_RES_IDS.size(); i++) {
            items.add(new TransformItemData("id_" + (i + 1), "This is item # " + (i + 1), AVATAR_RES_IDS.get(i)));
        }
        mItems.setValue(items);
    }

    public LiveData<List<TransformItemData>> getTexts() {
        return mItems;
    }
}

