
package com.first2d.app;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.first2d.core.project.ProjectException;
import com.first2d.core.project.ProjectIssue;

/** Small Android UI and background-task helpers shared by the IDE screens. */
public final class Ui {

	private static final ExecutorService IO = Executors.newSingleThreadExecutor();
	private static final Handler MAIN = new Handler(Looper.getMainLooper());

	private Ui () {
	}

	public interface Callback<T> {
		void onResult (T value, Throwable error);
	}

	public static <T> void async (final Callable<T> task, final Callback<T> callback) {
		IO.execute(new Runnable() {
			@Override
			public void run () {
				T value = null;
				Throwable failure = null;
				try {
					value = task.call();
				} catch (Throwable t) {
					failure = t;
				}
				final T result = value;
				final Throwable error = failure;
				MAIN.post(new Runnable() {
					@Override
					public void run () {
						callback.onResult(result, error);
					}
				});
			}
		});
	}

	public static LinearLayout vertical (Context context) {
		LinearLayout layout = new LinearLayout(context);
		layout.setOrientation(LinearLayout.VERTICAL);
		layout.setLayoutParams(
			new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		return layout;
	}

	public static LinearLayout horizontal (Context context) {
		LinearLayout layout = new LinearLayout(context);
		layout.setOrientation(LinearLayout.HORIZONTAL);
		layout.setGravity(Gravity.CENTER_VERTICAL);
		layout.setLayoutParams(
			new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		return layout;
	}

	public static TextView text (Context context, String value, boolean headline) {
		TextView view = new TextView(context);
		view.setText(value == null ? "" : value);
		view.setTextColor(ContextCompat.getColor(context, headline ? R.color.first2d_text : R.color.first2d_text_secondary));
		view.setTextSize(headline ? 22 : 16);
		if (headline) {
			view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
		}
		view.setLayoutParams(
			new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		return view;
	}

	public static Button button (Context context, String label, View.OnClickListener listener) {
		Button button = new Button(context);
		button.setText(label);
		button.setAllCaps(false);
		button.setOnClickListener(listener);
		return button;
	}

	public static ScrollView scroll (Context context, LinearLayout content) {
		ScrollView scroll = new ScrollView(context);
		scroll.setFillViewport(true);
		scroll.addView(content,
			new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
		return scroll;
	}

	public static int spacing (Context context) {
		return context.getResources().getDimensionPixelSize(R.dimen.first2d_spacing);
	}

	public static void pad (View view, int amount) {
		view.setPadding(amount, amount, amount, amount);
	}

	public static String errorMessage (Throwable error) {
		if (error == null) {
			return "Unknown error";
		}
		if (error instanceof ProjectException) {
			StringBuilder message = new StringBuilder();
			for (ProjectIssue issue : ((ProjectException)error).issues()) {
				if (message.length() > 0) {
					message.append('\n');
				}
				message.append(issue.message());
			}
			if (message.length() > 0) {
				return message.toString();
			}
		}
		String message = error.getMessage();
		return message == null || message.length() == 0 ? error.getClass().getSimpleName() : message;
	}

	public static void showError (Activity activity, Throwable error) {
		new AlertDialog.Builder(activity).setTitle(R.string.error_title).setMessage(errorMessage(error))
			.setPositiveButton(R.string.ok, null).show();
	}

	public static void toast (Context context, String message) {
		Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
	}
}
