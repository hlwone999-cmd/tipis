package id.tipis.app.util;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.function.Consumer;

import id.tipis.app.R;

/** Dialog input tunggal dengan validasi inline. */
public final class InputDialog {

    public interface Validator {
        /** @return pesan error, atau null bila valid. */
        String validate(String value);
    }

    private InputDialog() {
    }

    public static void show(Context context, String title, String hint, String initial,
                            String helper, int inputType, Validator validator,
                            Consumer<String> onOk) {
        show(context, title, hint, initial, helper, inputType, validator, null, onOk);
    }

    public static void show(Context context, String title, String hint, String initial,
                            String helper, int inputType, Validator validator,
                            Runnable onCancel, Consumer<String> onOk) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_input, null, false);
        TextInputLayout layout = view.findViewById(R.id.inputLayout);
        EditText input = view.findViewById(R.id.input);
        View helperView = view.findViewById(R.id.helper);

        layout.setHint(hint);
        input.setInputType(inputType);
        if (initial != null) {
            input.setText(initial);
            input.setSelection(initial.length());
        }
        if (helper != null && !helper.isEmpty()) {
            ((android.widget.TextView) helperView).setText(helper);
            helperView.setVisibility(View.VISIBLE);
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setView(view)
                .setNegativeButton(R.string.cancel, (dialog, which) -> {
                    if (onCancel != null) {
                        onCancel.run();
                    }
                })
                .setPositiveButton(R.string.dialog_ok, null)
                .setOnCancelListener(dialog -> {
                    if (onCancel != null) {
                        onCancel.run();
                    }
                });

        androidx.appcompat.app.AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {
                        String value = input.getText() == null
                                ? "" : input.getText().toString().trim();
                        String error = validator == null ? null : validator.validate(value);
                        if (error != null) {
                            layout.setError(error);
                            return;
                        }
                        layout.setError(null);
                        hideKeyboard(context, input);
                        dialog.dismiss();
                        onOk.accept(value);
                    });
            input.requestFocus();
            if (dialog.getWindow() != null) {
                dialog.getWindow().setSoftInputMode(
                        android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            }
        });
        dialog.show();
    }

    private static void hideKeyboard(Context context, View view) {
        InputMethodManager imm = (InputMethodManager)
                context.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }
}
