package com.first2d.app;

import java.io.File;
import java.util.concurrent.Callable;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.first2d.core.project.Orientation;
import com.first2d.core.project.ProjectSettings;
import com.first2d.core.project.ProjectType;

/** Real project-creation wizard backed by the core template engine. */
public final class CreateProjectActivity extends AppCompatActivity {

	public static final String EXTRA_PROJECT_PATH = "com.first2d.app.extra.PROJECT_PATH";

	private EditText name;
	private EditText packageName;
	private EditText width;
	private EditText height;
	private Spinner type;
	private Spinner orientation;
	private Button create;
	private ProgressBar progress;
	private TextView error;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_create_project);
		name = findViewById(R.id.project_name);
		packageName = findViewById(R.id.project_package);
		width = findViewById(R.id.project_width);
		height = findViewById(R.id.project_height);
		type = findViewById(R.id.project_type);
		orientation = findViewById(R.id.project_orientation);
		create = findViewById(R.id.create_project);
		progress = findViewById(R.id.create_progress);
		error = findViewById(R.id.create_error);
		create.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				create();
			}
		});
	}

	private void create() {
		final ProjectSettings settings;
		try {
			settings = new ProjectSettings().name(name.getText().toString().trim())
					.packageName(packageName.getText().toString().trim())
					.type(type.getSelectedItemPosition() == 1 ? ProjectType.TYPE_3D : ProjectType.TYPE_2D)
					.orientation(orientation.getSelectedItemPosition() == 1 ? Orientation.PORTRAIT
							: orientation.getSelectedItemPosition() == 2 ? Orientation.SENSOR : Orientation.LANDSCAPE)
					.width(Integer.parseInt(width.getText().toString().trim()))
					.height(Integer.parseInt(height.getText().toString().trim()));
		} catch (NumberFormatException e) {
			error.setText("Width and height must be whole numbers.");
			return;
		}
		create.setEnabled(false);
		progress.setVisibility(View.VISIBLE);
		error.setText("");
		Ui.async(new Callable<File>() {
			@Override
			public File call() throws Exception {
				return ProjectRepository.get(getApplicationContext()).manager().createProject(settings).root();
			}
		}, new Ui.Callback<File>() {
			@Override
			public void onResult(File value, Throwable failure) {
				create.setEnabled(true);
				progress.setVisibility(View.GONE);
				if (failure != null) {
					error.setText(Ui.errorMessage(failure));
					return;
				}
				android.content.Intent result = new android.content.Intent();
				result.putExtra(EXTRA_PROJECT_PATH, value.getAbsolutePath());
				setResult(RESULT_OK, result);
				finish();
			}
		});
	}
}
