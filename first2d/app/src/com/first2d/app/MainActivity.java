package com.first2d.app;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.concurrent.Callable;

import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.badlogic.gdx.Version;
import com.first2d.core.archive.ArchiveReport;
import com.first2d.core.archive.ProjectArchive;
import com.first2d.core.assets.AssetImportResult;
import com.first2d.core.assets.AssetImporter;
import com.first2d.core.files.FileOperations;
import com.first2d.core.project.ProjectMetadata;
import com.first2d.core.project.ProjectSession;
import com.first2d.core.project.RecentProject;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/** Main mobile IDE shell. Game execution is intentionally not faked in Phase 1. */
public final class MainActivity extends AppCompatActivity {

	private static final int REQUEST_CREATE = 1;
	private static final int REQUEST_IMPORT_PROJECT = 2;
	private static final int REQUEST_IMPORT_ASSET = 3;

	private ProjectRepository repository;
	private ProjectSession currentProject;
	private FileOperations currentFiles;
	private String editingPath;
	private int currentSection = R.id.nav_home;
	private int generation;
	private TextView title;
	private Button closeProject;
	private FrameLayout content;
	private BottomNavigationView navigation;
	private boolean changingNavigation;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_main);
		title = findViewById(R.id.project_title);
		closeProject = findViewById(R.id.close_project);
		content = findViewById(R.id.content);
		closeProject.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				closeCurrentProject();
			}
		});
		try {
			repository = ProjectRepository.get(this);
		} catch (IOException e) {
			Ui.showError(this, e);
		}
		navigation = findViewById(R.id.bottom_navigation);
		navigation.setOnNavigationItemSelectedListener(new BottomNavigationView.OnNavigationItemSelectedListener() {
			@Override
			public boolean onNavigationItemSelected(MenuItem item) {
				if (!changingNavigation) {
					showSection(item.getItemId());
				}
				return true;
			}
		});
		navigation.setOnNavigationItemReselectedListener(new BottomNavigationView.OnNavigationItemReselectedListener() {
			@Override
			public void onNavigationItemReselected(MenuItem item) {
				if (item.getItemId() == R.id.nav_more) {
					showSection(R.id.nav_more);
				}
			}
		});
		showSection(R.id.nav_home);
	}

	private void showSection(int id) {
		currentSection = id;
		int navigationId = id == R.id.nav_code || id == R.id.nav_run || id == R.id.nav_settings ? R.id.nav_more : id;
		selectNavigationItem(navigationId);
		generation++;
		if (currentProject == null) {
			title.setText(R.string.app_name);
			closeProject.setVisibility(View.GONE);
		} else {
			title.setText(currentProject.metadata().name());
			closeProject.setVisibility(View.VISIBLE);
		}
		if (id == R.id.nav_projects) {
			showProjects();
		} else if (id == R.id.nav_files) {
			showFiles();
		} else if (id == R.id.nav_code) {
			showCode();
		} else if (id == R.id.nav_assets) {
			showAssets();
		} else if (id == R.id.nav_run) {
			showRun();
		} else if (id == R.id.nav_settings) {
			showSettings();
		} else if (id == R.id.nav_more) {
			showMore();
		} else {
			showHome();
		}
	}

	private void selectNavigationItem(int id) {
		if (navigation == null || navigation.getSelectedItemId() == id) {
			return;
		}
		changingNavigation = true;
		try {
			navigation.setSelectedItemId(id);
		} finally {
			changingNavigation = false;
		}
	}

	private void setContent(View view) {
		content.removeAllViews();
		content.addView(view, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
				FrameLayout.LayoutParams.MATCH_PARENT));
	}

	private LinearLayout page() {
		LinearLayout page = Ui.vertical(this);
		Ui.pad(page, Ui.spacing(this));
		return page;
	}

	private Button action(String label, View.OnClickListener listener) {
		Button button = Ui.button(this, label, listener);
		button.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
				LinearLayout.LayoutParams.WRAP_CONTENT));
		return button;
	}

	private void showHome() {
		LinearLayout page = page();
		LinearLayout header = Ui.horizontal(this);
		ImageView logo = new ImageView(this);
		int logoSize = (int)(48 * getResources().getDisplayMetrics().density);
		logo.setLayoutParams(new LinearLayout.LayoutParams(logoSize, logoSize));
		logo.setImageResource(R.drawable.ic_first2d);
		header.addView(logo);
		LinearLayout titles = Ui.vertical(this);
		titles.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
		titles.addView(Ui.text(this, "FIRST2D", true));
		titles.addView(Ui.text(this, "Code-first 2D & 3D game development", false));
		header.addView(titles);
		page.addView(header);
		page.addView(action("Create New Project", new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				startActivityForResult(new Intent(MainActivity.this, CreateProjectActivity.class), REQUEST_CREATE);
			}
		}));
		page.addView(action("Open Project", new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showSection(R.id.nav_projects);
			}
		}));
		page.addView(action("Import Project", new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				importProject();
			}
		}));
		page.addView(Ui.text(this, "Recent Projects", true));
		LinearLayout recents = Ui.vertical(this);
		page.addView(recents);
		page.addView(action("Documentation", new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				startActivity(new Intent(MainActivity.this, DocumentationActivity.class));
			}
		}));
		page.addView(action("Engine Information", new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				new AlertDialog.Builder(MainActivity.this).setTitle("Engine Information")
						.setMessage("libGDX " + Version.VERSION + "\nFIRST2D 0.1.0\nJava 8 · Android API 21+")
						.setPositiveButton(android.R.string.ok, null).show();
			}
		}));
		setContent(Ui.scroll(this, page));
		loadRecents(recents, false, generation);
	}

	private void showProjects() {
		LinearLayout page = page();
		page.addView(Ui.text(this, "Projects", true));
		page.addView(action("Create New Project", new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				startActivityForResult(new Intent(MainActivity.this, CreateProjectActivity.class), REQUEST_CREATE);
			}
		}));
		LinearLayout list = Ui.vertical(this);
		page.addView(list);
		setContent(Ui.scroll(this, page));
		loadRecents(list, true, generation);
	}

	private void loadRecents(final LinearLayout target, final boolean manage, final int request) {
		if (repository == null) {
			return;
		}
		Ui.async(new Callable<List<RecentProject>>() {
			@Override
			public List<RecentProject> call() throws Exception {
				return repository.manager().recentProjects();
			}
		}, new Ui.Callback<List<RecentProject>>() {
			@Override
			public void onResult(List<RecentProject> value, Throwable error) {
				if (request != generation) {
					return;
				}
				if (error != null) {
					Ui.showError(MainActivity.this, error);
					return;
				}
				ProjectListPanel panel = new ProjectListPanel(MainActivity.this, projectListener());
				panel.setManage(manage);
				panel.setProjects(value);
				target.removeAllViews();
				target.addView(panel);
			}
		});
	}

	private ProjectListPanel.Listener projectListener() {
		return new ProjectListPanel.Listener() {
			@Override
			public void onOpen(RecentProject project) {
				openProject(new File(project.path()));
			}

			@Override
			public void onArchive(RecentProject project) {
				archiveProject(project);
			}

			@Override
			public void onRename(RecentProject project) {
				renameProject(project);
			}

			@Override
			public void onDuplicate(RecentProject project) {
				duplicateProject(project);
			}

			@Override
			public void onDelete(RecentProject project) {
				confirmDeleteProject(project);
			}
		};
	}

	private void openProject(final File file) {
		if (repository == null) {
			return;
		}
		Ui.async(new Callable<ProjectSession>() {
			@Override
			public ProjectSession call() throws Exception {
				return repository.manager().openProject(file);
			}
		}, new Ui.Callback<ProjectSession>() {
			@Override
			public void onResult(ProjectSession value, Throwable error) {
				if (error != null) {
					Ui.showError(MainActivity.this, error);
					return;
				}
				try {
					currentFiles = new FileOperations(value.root());
				} catch (IOException e) {
					Ui.showError(MainActivity.this, e);
					return;
				}
				currentProject = value;
				editingPath = null;
				showSection(R.id.nav_files);
				Ui.toast(MainActivity.this, getString(R.string.project_opened));
			}
		});
	}

	private void closeCurrentProject() {
		if (currentProject == null || repository == null) {
			return;
		}
		final File root = currentProject.root();
		Ui.async(new Callable<Void>() {
			@Override
			public Void call() throws Exception {
				repository.manager().closeProject(root);
				return null;
			}
		}, new Ui.Callback<Void>() {
			@Override
			public void onResult(Void value, Throwable error) {
				if (error != null) {
					Ui.showError(MainActivity.this, error);
					return;
				}
				currentProject = null;
				currentFiles = null;
				editingPath = null;
				showSection(R.id.nav_home);
			}
		});
	}

	private void archiveProject(final RecentProject project) {
		if (repository == null) {
			return;
		}
		final boolean archived = !project.archived();
		Ui.async(new Callable<ProjectMetadata>() {
			@Override
			public ProjectMetadata call() throws Exception {
				return repository.manager().archiveProject(new File(project.path()), archived);
			}
		}, new Ui.Callback<ProjectMetadata>() {
			@Override
			public void onResult(ProjectMetadata value, Throwable error) {
				if (error != null) {
					Ui.showError(MainActivity.this, error);
				} else {
					showSection(currentSection);
				}
			}
		});
	}

	private void renameProject(final RecentProject project) {
		if (repository == null) {
			return;
		}
		final File oldRoot = new File(project.path());
		final EditText input = new EditText(this);
		input.setSingleLine(true);
		input.setText(project.name());
		input.setSelection(project.name().length());
		new AlertDialog.Builder(this).setTitle("Rename project").setView(input)
				.setNegativeButton(android.R.string.cancel, null)
				.setPositiveButton("Rename", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						final String newName = input.getText().toString().trim();
						Ui.async(new Callable<ProjectSession>() {
							@Override
							public ProjectSession call() throws Exception {
								return repository.manager().renameProject(oldRoot, newName);
							}
						}, new Ui.Callback<ProjectSession>() {
							@Override
							public void onResult(ProjectSession value, Throwable error) {
								if (error != null) {
									Ui.showError(MainActivity.this, error);
									return;
								}
								if (currentProject != null && currentProject.root().equals(oldRoot)) {
									try {
										currentFiles = new FileOperations(value.root());
									} catch (IOException e) {
										Ui.showError(MainActivity.this, e);
										return;
									}
									currentProject = value;
									editingPath = null;
								}
								showSection(currentSection);
								Ui.toast(MainActivity.this, "Project renamed");
							}
						});
					}
				}).show();
	}

	private void duplicateProject(final RecentProject project) {
		if (repository == null) {
			return;
		}
		final File source = new File(project.path());
		final EditText input = new EditText(this);
		input.setSingleLine(true);
		input.setText(project.name() + " Copy");
		input.setSelection(input.getText().length());
		new AlertDialog.Builder(this).setTitle("Duplicate project").setView(input)
				.setNegativeButton(android.R.string.cancel, null)
				.setPositiveButton("Duplicate", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						final String newName = input.getText().toString().trim();
						Ui.async(new Callable<File>() {
							@Override
							public File call() throws Exception {
								return repository.manager().duplicateProject(source, newName);
							}
						}, new Ui.Callback<File>() {
							@Override
							public void onResult(File value, Throwable error) {
								if (error != null) {
									Ui.showError(MainActivity.this, error);
									return;
								}
								showSection(currentSection);
								Ui.toast(MainActivity.this, "Project duplicated: " + value.getName());
							}
						});
					}
				}).show();
	}

	private void confirmDeleteProject(final RecentProject project) {
		new AlertDialog.Builder(this).setTitle("Delete project?")
				.setMessage("Delete " + project.path() + "? This cannot be undone.")
				.setNegativeButton(android.R.string.cancel, null)
				.setPositiveButton("Delete", new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						deleteProject(project);
					}
				}).show();
	}

	private void deleteProject(final RecentProject project) {
		if (repository == null) {
			return;
		}
		Ui.async(new Callable<Void>() {
			@Override
			public Void call() throws Exception {
				repository.manager().deleteProject(new File(project.path()));
				return null;
			}
		}, new Ui.Callback<Void>() {
			@Override
			public void onResult(Void value, Throwable error) {
				if (error != null) {
					Ui.showError(MainActivity.this, error);
					return;
				}
				if (currentProject != null && currentProject.root().equals(new File(project.path()))) {
					currentProject = null;
					currentFiles = null;
				}
				showSection(currentSection);
			}
		});
	}

	private void importProject() {
		Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
		intent.setType("application/zip");
		intent.addCategory(Intent.CATEGORY_OPENABLE);
		startActivityForResult(intent, REQUEST_IMPORT_PROJECT);
	}

	private void importProjectUri(final Uri uri) {
		if (repository == null) {
			return;
		}
		Ui.async(new Callable<ArchiveReport>() {
			@Override
			public ArchiveReport call() throws Exception {
				File temporary = File.createTempFile("first2d-import-", ".zip", getCacheDir());
				try {
					InputStream in = getContentResolver().openInputStream(uri);
					if (in == null) {
						throw new IOException("Could not open the selected ZIP");
					}
					try {
						OutputStream out = new FileOutputStream(temporary, false);
						try {
							copy(in, out);
						} finally {
							out.close();
						}
					} finally {
						in.close();
					}
					return new ProjectArchive().importProject(temporary, repository.workspace());
				} finally {
					temporary.delete();
				}
			}
		}, new Ui.Callback<ArchiveReport>() {
			@Override
			public void onResult(ArchiveReport value, Throwable error) {
				if (error != null) {
					Ui.showError(MainActivity.this, error);
				} else if (!value.isSuccess() || value.projectRoot() == null) {
					Ui.showError(MainActivity.this, new IOException(join(value.errors())));
				} else {
					showWarnings("Project import warnings", value.warnings());
					Ui.toast(MainActivity.this, "Project imported");
					openProject(value.projectRoot());
				}
			}
		});
	}

	private void importAssetUri(final Uri uri) {
		if (currentProject == null) {
			return;
		}
		final String name = displayName(uri);
		final File projectRoot = currentProject.root();
		Ui.async(new Callable<AssetImportResult>() {
			@Override
			public AssetImportResult call() throws Exception {
				InputStream in = getContentResolver().openInputStream(uri);
				if (in == null) {
					throw new IOException("Could not open the selected asset");
				}
				try {
					return new AssetImporter().importStream(projectRoot, name, in, "imported");
				} finally {
					in.close();
				}
			}
		}, new Ui.Callback<AssetImportResult>() {
			@Override
			public void onResult(AssetImportResult value, Throwable error) {
				if (error != null) {
					Ui.showError(MainActivity.this, error);
					return;
				}
				String message = value.files().size() + " asset entr" + (value.files().size() == 1 ? "y" : "ies")
						+ " processed";
				if (!value.isSuccess()) {
					message += "\nImport incomplete: " + value.missingDependencies().size()
							+ " missing dependencies; " + value.errorCount() + " total errors";
					for (String warning : value.warnings()) {
						message += "\n" + warning;
					}
					new AlertDialog.Builder(MainActivity.this).setTitle("Asset import incomplete")
							.setMessage(message).setPositiveButton(android.R.string.ok, null).show();
				} else if (!value.warnings().isEmpty()) {
					showWarnings("Asset import warnings", value.warnings());
					Ui.toast(MainActivity.this, message);
				} else {
					Ui.toast(MainActivity.this, message);
				}
				showSection(R.id.nav_assets);
			}
		});
	}

	private void showWarnings(String title, List<String> warnings) {
		if (warnings.isEmpty()) {
			return;
		}
		new AlertDialog.Builder(this).setTitle(title).setMessage(join(warnings))
				.setPositiveButton(android.R.string.ok, null).show();
	}

	private String displayName(Uri uri) {
		String name = "asset.bin";
		Cursor cursor = getContentResolver().query(uri, new String[] { OpenableColumns.DISPLAY_NAME }, null, null,
				null);
		if (cursor != null) {
			try {
				if (cursor.moveToFirst()) {
					int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
					if (index >= 0) {
						name = cursor.getString(index);
					}
				}
			} finally {
				cursor.close();
			}
		}
		name = new File(name).getName();
		return name.length() == 0 ? "asset.bin" : name;
	}

	private void showFiles() {
		if (currentProject == null || currentFiles == null) {
			setContent(noProject());
			return;
		}
		LinearLayout page = page();
		FileExplorerPanel panel = new FileExplorerPanel(this, currentFiles, fileListener());
		page.addView(panel, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
		setContent(page);
	}

	private FileExplorerPanel.Listener fileListener() {
		return new FileExplorerPanel.Listener() {
			@Override
			public void onOpenFile(String path) {
				editingPath = path;
				showSection(R.id.nav_code);
			}

			@Override
			public void onError(Throwable error) {
				Ui.showError(MainActivity.this, error);
			}

			@Override
			public void onMessage(String message) {
				Ui.toast(MainActivity.this, message);
			}
		};
	}

	private void showCode() {
		if (currentProject == null || currentFiles == null) {
			setContent(noProject());
			return;
		}
		if (editingPath == null) {
			LinearLayout page = page();
			page.addView(Ui.text(this, "Select a source file in Files first.", false));
			page.addView(action("Open Files", new View.OnClickListener() {
				@Override
				public void onClick(View v) {
					showSection(R.id.nav_files);
				}
			}));
			setContent(page);
			return;
		}
		LinearLayout page = page();
		CodeEditorPanel editor = new CodeEditorPanel(this, currentFiles, editingPath, new CodeEditorPanel.Listener() {
			@Override
			public void onSaved(String path) {
				Ui.toast(MainActivity.this, getString(R.string.file_saved));
			}

			@Override
			public void onError(Throwable error) {
				Ui.showError(MainActivity.this, error);
			}
		});
		page.addView(editor, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
		setContent(page);
	}

	private void showAssets() {
		if (currentProject == null || currentFiles == null) {
			setContent(noProject());
			return;
		}
		LinearLayout page = page();
		page.addView(action("Import Asset", new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
				intent.setType("*/*");
				intent.addCategory(Intent.CATEGORY_OPENABLE);
				startActivityForResult(intent, REQUEST_IMPORT_ASSET);
			}
		}));
		FileExplorerPanel panel = new FileExplorerPanel(this, currentFiles, "assets", fileListener());
		page.addView(panel, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
		setContent(page);
	}

	private void showMore() {
		LinearLayout page = page();
		page.addView(Ui.text(this, "More", true));
		page.addView(Ui.text(this, "Editor, runtime, and app information", false));
		page.addView(action("Code Editor", new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showSection(R.id.nav_code);
			}
		}));
		page.addView(action("Run", new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showSection(R.id.nav_run);
			}
		}));
		page.addView(action("Settings", new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showSection(R.id.nav_settings);
			}
		}));
		page.addView(action("Documentation", new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				startActivity(new Intent(MainActivity.this, DocumentationActivity.class));
			}
		}));
		setContent(Ui.scroll(this, page));
	}

	private void showRun() {
		LinearLayout page = page();
		page.addView(Ui.text(this, "Run", true));
		page.addView(Ui.text(this, getString(R.string.runtime_pending), false));
		setContent(page);
	}

	private void showSettings() {
		LinearLayout page = page();
		page.addView(Ui.text(this, "Settings", true));
		page.addView(Ui.text(this, getString(R.string.workspace) + "\n"
				+ (repository == null ? "unavailable" : repository.workspace().getAbsolutePath()), false));
		page.addView(Ui.text(this, getString(R.string.engine_version) + ": libGDX " + Version.VERSION
				+ "\nFIRST2D: 0.1.0", false));
		page.addView(action("Documentation", new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				startActivity(new Intent(MainActivity.this, DocumentationActivity.class));
			}
		}));
		setContent(page);
	}

	private View noProject() {
		LinearLayout page = page();
		page.addView(Ui.text(this, getString(R.string.no_project), false));
		page.addView(action("Open Project", new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showSection(R.id.nav_projects);
			}
		}));
		return Ui.scroll(this, page);
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (resultCode != RESULT_OK || data == null) {
			return;
		}
		if (requestCode == REQUEST_CREATE) {
			String path = data.getStringExtra(CreateProjectActivity.EXTRA_PROJECT_PATH);
			if (path != null) {
				openProject(new File(path));
			}
		} else if (requestCode == REQUEST_IMPORT_PROJECT && data.getData() != null) {
			importProjectUri(data.getData());
		} else if (requestCode == REQUEST_IMPORT_ASSET && data.getData() != null) {
			importAssetUri(data.getData());
		}
	}

	@Override
	public void onTrimMemory(int level) {
		super.onTrimMemory(level);
		// The IDE keeps no bitmap/tokenizer cache; project contents are disk-backed.
	}

	private static void copy(InputStream in, OutputStream out) throws IOException {
		byte[] buffer = new byte[8192];
		int count;
		while ((count = in.read(buffer)) >= 0) {
			if (count > 0) {
				out.write(buffer, 0, count);
			}
		}
	}

	private static String join(List<String> values) {
		StringBuilder out = new StringBuilder();
		for (String value : values) {
			if (out.length() > 0) {
				out.append('\n');
			}
			out.append(value);
		}
		return out.length() == 0 ? "Import failed" : out.toString();
	}
}
