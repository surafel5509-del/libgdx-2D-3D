package com.first2d.app;

import java.util.List;
import java.util.concurrent.Callable;

import android.content.Context;
import android.content.DialogInterface;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.first2d.core.files.FileEntry;
import com.first2d.core.files.FileOperations;
import com.first2d.core.files.ProtectedPaths;

/** Real project-relative file browser with confirmation for destructive actions. */
public final class FileExplorerPanel extends LinearLayout {

	public interface Listener {
		void onOpenFile(String path);

		void onError(Throwable error);

		void onMessage(String message);
	}

	private final FileOperations files;
	private final Listener listener;
	private final LinearLayout rows;
	private String directory = "";
	private FileEntry selected;
	private int generation;

	public FileExplorerPanel(Context context, FileOperations files, Listener listener) {
		this(context, files, "", listener);
	}

	public FileExplorerPanel(Context context, FileOperations files, String initialDirectory, Listener listener) {
		super(context);
		this.files = files;
		this.listener = listener;
		this.directory = initialDirectory == null ? "" : initialDirectory;
		setOrientation(VERTICAL);
		LinearLayout navigation = Ui.horizontal(context);
		navigation.addView(Ui.button(context, "Up", new OnClickListener() {
			@Override
			public void onClick(View v) {
				up();
			}
		}));
		navigation.addView(Ui.button(context, "New File", new OnClickListener() {
			@Override
			public void onClick(View v) {
				create(false);
			}
		}));
		navigation.addView(Ui.button(context, "New Folder", new OnClickListener() {
			@Override
			public void onClick(View v) {
				create(true);
			}
		}));
		addView(navigation);
		LinearLayout actions = Ui.horizontal(context);
		actions.addView(Ui.button(context, "Rename", new OnClickListener() {
			@Override
			public void onClick(View v) {
				rename();
			}
		}));
		actions.addView(Ui.button(context, "Delete", new OnClickListener() {
			@Override
			public void onClick(View v) {
				delete();
			}
		}));
		addView(actions);
		rows = Ui.vertical(context);
		ScrollView scroll = new ScrollView(context);
		scroll.setFillViewport(true);
		scroll.addView(rows, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
				FrameLayout.LayoutParams.WRAP_CONTENT));
		addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
		render();
	}

	private void render() {
		final int request = ++generation;
		final String requestedDirectory = directory;
		Ui.async(new Callable<List<FileEntry>>() {
			@Override
			public List<FileEntry> call() throws Exception {
				return files.list(requestedDirectory);
			}
		}, new Ui.Callback<List<FileEntry>>() {
			@Override
			public void onResult(List<FileEntry> value, Throwable error) {
				if (request != generation) {
					return;
				}
				if (error != null) {
					listener.onError(error);
					return;
				}
				rows.removeAllViews();
				for (final FileEntry entry : value) {
					addRow(entry);
				}
				if (value.isEmpty()) {
					rows.addView(Ui.text(getContext(), "This folder is empty.", false));
				}
			}
		});
	}

	private void addRow(final FileEntry entry) {
		LinearLayout row = Ui.horizontal(getContext());
		Ui.pad(row, Ui.spacing(getContext()) / 2);
		row.setOnClickListener(new OnClickListener() {
			@Override
			public void onClick(View v) {
				selected = entry;
				listener.onMessage("Selected " + entry.path());
			}
		});
		TextView name = Ui.text(getContext(), entry.name() + (entry.isDirectory() ? "/" : ""), false);
		name.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
		row.addView(name);
		row.addView(Ui.button(getContext(), "Open", new OnClickListener() {
			@Override
			public void onClick(View v) {
				selected = entry;
				if (entry.isDirectory()) {
					directory = entry.path();
					selected = null;
					render();
				} else {
					listener.onOpenFile(entry.path());
				}
			}
		}));
		rows.addView(row);
	}

	private void up() {
		int slash = directory.lastIndexOf('/');
		directory = slash < 0 ? "" : directory.substring(0, slash);
		selected = null;
		render();
	}

	private void create(final boolean folder) {
		final EditText input = input("Name");
		new AlertDialog.Builder(getContext()).setTitle(folder ? "Create folder" : "Create file").setView(input)
				.setNegativeButton(android.R.string.cancel, null)
				.setPositiveButton("Create", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						final String path = child(input.getText().toString());
						Ui.async(new Callable<Void>() {
							@Override
							public Void call() throws Exception {
								if (folder) {
									files.createDirectory(path);
								} else {
									files.createFile(path);
								}
								return null;
							}
						}, new Ui.Callback<Void>() {
							@Override
							public void onResult(Void value, Throwable error) {
								if (error != null) {
									listener.onError(error);
								} else {
									listener.onMessage("Created " + path);
									render();
								}
							}
						});
					}
				}).show();
	}

	private void rename() {
		if (selected == null) {
			listener.onMessage("Select a file or folder first.");
			return;
		}
		final String oldPath = selected.path();
		final String destinationDirectory = directory;
		final boolean protectedPath = ProtectedPaths.isProtected(files.root(), oldPath);
		final EditText input = input(selected.name());
		AlertDialog.Builder builder = new AlertDialog.Builder(getContext()).setTitle("Rename " + oldPath).setView(input)
				.setNegativeButton(android.R.string.cancel, null)
				.setPositiveButton(protectedPath ? "Rename anyway" : "Rename",
						new DialogInterface.OnClickListener() {
							@Override
							public void onClick(DialogInterface dialog, int which) {
								final String newPath = child(destinationDirectory, input.getText().toString());
								Ui.async(new Callable<Void>() {
									@Override
									public Void call() throws Exception {
										files.rename(oldPath, newPath, protectedPath);
										return null;
									}
								}, new Ui.Callback<Void>() {
									@Override
									public void onResult(Void value, Throwable error) {
										if (error != null) {
											listener.onError(error);
										} else {
											listener.onMessage("Renamed " + oldPath);
											render();
										}
									}
								});
							}
						});
		if (protectedPath) {
			builder.setMessage("This is an essential FIRST2D project entry. Renaming it requires explicit confirmation: "
					+ oldPath);
		}
		builder.show();
	}

	private void delete() {
		if (selected == null) {
			listener.onMessage("Select a file or folder first.");
			return;
		}
		final String path = selected.path();
		final boolean protectedPath = ProtectedPaths.isProtected(files.root(), path);
		String message = "Delete " + path + "?";
		if (protectedPath) {
			message += "\nThis is an essential FIRST2D project file. This action requires explicit confirmation.";
		}
		new AlertDialog.Builder(getContext()).setTitle("Delete project entry").setMessage(message)
				.setNegativeButton(android.R.string.cancel, null)
				.setPositiveButton("Delete", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						Ui.async(new Callable<Void>() {
							@Override
							public Void call() throws Exception {
								files.delete(path, protectedPath);
								return null;
							}
						}, new Ui.Callback<Void>() {
							@Override
							public void onResult(Void value, Throwable error) {
								if (error != null) {
									listener.onError(error);
								} else {
									listener.onMessage("Deleted " + path);
									selected = null;
									render();
								}
							}
						});
					}
				}).show();
	}

	private EditText input(String value) {
		EditText input = new EditText(getContext());
		input.setSingleLine(true);
		input.setText(value);
		input.setSelection(value.length());
		return input;
	}

	private String child(String name) {
		return child(directory, name);
	}

	private static String child(String parent, String name) {
		return parent.length() == 0 ? name : parent + "/" + name;
	}
}
