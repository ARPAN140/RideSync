package com.ridesync.app.utils;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.button.MaterialButton;
import com.ridesync.app.R;

/**
 * Dialog fragment for entering a custom destination name.
 * Shows a simple text input with GO and Cancel buttons.
 */
public class CustomDestinationDialog extends DialogFragment {

    private OnDestinationEnteredListener listener;

    public interface OnDestinationEnteredListener {
        void onDestinationEntered(String destination, int vacantSeats);
    }

    public void setOnDestinationEnteredListener(OnDestinationEnteredListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_custom_destination, container, false);

        EditText etDestination = view.findViewById(R.id.et_custom_destination);
        EditText etSeats = view.findViewById(R.id.et_vacant_seats);
        MaterialButton btnGo = view.findViewById(R.id.btn_go);
        MaterialButton btnCancel = view.findViewById(R.id.btn_cancel);

        btnGo.setOnClickListener(v -> {
            String destination = etDestination.getText().toString().trim();
            if (destination.isEmpty()) {
                etDestination.setError(getString(R.string.destination_empty_error));
                etDestination.requestFocus();
                return;
            }
            if (destination.length() > 50) {
                etDestination.setError("Destination name too long");
                etDestination.requestFocus();
                return;
            }

            // Parse vacant seats (default to 1)
            int seats = 1;
            String seatsStr = etSeats.getText().toString().trim();
            if (!seatsStr.isEmpty()) {
                try {
                    seats = Integer.parseInt(seatsStr);
                    if (seats < 1) seats = 1;
                    if (seats > 6) seats = 6;
                } catch (NumberFormatException e) {
                    seats = 1;
                }
            }

            if (listener != null) {
                listener.onDestinationEntered(destination, seats);
            }
            dismiss();
        });

        btnCancel.setOnClickListener(v -> dismiss());

        return view;
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            dialog.getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
    }
}
