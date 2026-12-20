package com.sewabayi.app;

import android.view.LayoutInflater;
import android.view.View;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

/** Membuat deretan chip filter (pilih satu) di sebuah ChipGroup. */
public class FilterChips {

    public interface Listener {
        void onPilih(int index);
    }

    public static void pasang(ChipGroup group, String[] label, int awal, Listener listener) {
        LayoutInflater inflater = LayoutInflater.from(group.getContext());
        group.removeAllViews();
        for (int i = 0; i < label.length; i++) {
            Chip chip = (Chip) inflater.inflate(R.layout.chip_filter, group, false);
            chip.setId(View.generateViewId());
            chip.setText(label[i]);
            chip.setChecked(i == awal);
            final int index = i;
            chip.setOnClickListener(v -> listener.onPilih(index));
            group.addView(chip);
        }
    }

    public static void pilih(ChipGroup group, int index) {
        View v = group.getChildAt(index);
        if (v instanceof Chip) ((Chip) v).setChecked(true);
    }
}
