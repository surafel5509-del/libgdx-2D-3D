
package com.first2d.app;

import java.util.concurrent.Callable;

import android.content.Context;
import android.graphics.Color;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.first2d.core.files.FileOperations;

/** Phase-1 basic text editor with real file loading and saving. */
public final class CodeEditorPanel extends LinearLayout {

	public interface Listener {
		void onSaved (String path);

		void onError (Throwable error);
	}

	private final FileOperations files;
	private final String path;
	private final Listener listener;
	private final EditText editor;
	private final TextView status;

	public CodeEditorPanel (Context context, FileOperations files, String path, Listener listener) {
		super(context);
		this.files = files;
		this.path = path;
		this.listener = listener;
		setOrientation(VERTICAL);
		Ui.pad(this, Ui.spacing(context));
		addView(Ui.text(context, path, true));
		editor = new EditText(context);
		editor
			.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
		editor.setGravity(Gravity.TOP | Gravity.START);
		editor.setMinLines(20);
		editor.setTextColor(Color.WHITE);
		editor.setTextSize(16);
		editor.setBackgroundColor(ContextCompat.getColor(context, R.color.first2d_surface));
		editor.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
		addView(editor);
		status = Ui.text(context, "Loading…", false);
		addView(status);
		Button save = Ui.button(context, "Save", new OnClickListener() {
			@Override
			public void onClick (View v) {
				save();
			}
		});
		addView(save);
		load();
	}

	private void load () {
		Ui.async(new Callable<String>() {
			@Override
			public String call () throws Exception {
				return files.readText(path);
			}
		}, new Ui.Callback<String>() {
			@Override
			public void onResult (String value, Throwable error) {
				if (error != null) {
					status.setText(error.getMessage());
					listener.onError(error);
				} else {
					editor.setText(value);
					editor.setSelection(0);
					status.setText("Ready — basic Phase 1 editor");
				}
			}
		});
	}

	private void save () {
		final String text = editor.getText().toString();
		status.setText("Saving…");
		Ui.async(new Callable<Void>() {
			@Override
			public Void call () throws Exception {
				files.writeText(path, text);
				return null;
			}
		}, new Ui.Callback<Void>() {
			@Override
			public void onResult (Void value, Throwable error) {
				if (error != null) {
					status.setText("Save failed");
					listener.onError(error);
				} else {
					status.setText("Saved " + path);
					listener.onSaved(path);
				}
			}
		});
	}

}
