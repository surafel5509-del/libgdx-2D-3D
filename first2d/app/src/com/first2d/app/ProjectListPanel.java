package com.first2d.app;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.first2d.core.project.RecentProject;

/** Recent-project list with real open/archive/delete actions. */
public final class ProjectListPanel extends LinearLayout {

	public interface Listener {
		void onOpen(RecentProject project);

		void onArchive(RecentProject project);

		void onRename(RecentProject project);

		void onDuplicate(RecentProject project);

		void onDelete(RecentProject project);
	}

	private final Listener listener;
	private final LinearLayout rows;
	private boolean manage;

	public ProjectListPanel(Context context, Listener listener) {
		super(context);
		this.listener = listener;
		setOrientation(VERTICAL);
		rows = Ui.vertical(context);
		addView(rows);
	}

	public void setManage(boolean manage) {
		this.manage = manage;
	}

	public void setProjects(List<RecentProject> projects) {
		rows.removeAllViews();
		DateFormat format = DateFormat.getDateTimeInstance();
		for (final RecentProject project : projects) {
			LinearLayout card = Ui.vertical(getContext());
			Ui.pad(card, Ui.spacing(getContext()));
			card.setBackgroundColor(ContextCompat.getColor(getContext(), R.color.first2d_surface));
			TextView name = Ui.text(getContext(), project.name(), true);
			card.addView(name);
			String details = project.type().id() + (project.archived() ? " · archived" : "") + "\n"
					+ format.format(new Date(project.modifiedAt())) + "\n" + project.path();
			card.addView(Ui.text(getContext(), details, false));
			LinearLayout actions = Ui.horizontal(getContext());
			actions.addView(Ui.button(getContext(), "Open", new OnClickListener() {
				@Override
				public void onClick(View v) {
					listener.onOpen(project);
				}
			}));
			if (manage) {
				actions.addView(Ui.button(getContext(), project.archived() ? "Unarchive" : "Archive",
						new OnClickListener() {
							@Override
							public void onClick(View v) {
								listener.onArchive(project);
							}
						}));
				actions.addView(Ui.button(getContext(), "Delete", new OnClickListener() {
					@Override
					public void onClick(View v) {
						listener.onDelete(project);
					}
				}));
			}
			card.addView(actions);
			if (manage) {
				LinearLayout managementActions = Ui.horizontal(getContext());
				managementActions.addView(Ui.button(getContext(), "Rename", new OnClickListener() {
					@Override
					public void onClick(View v) {
						listener.onRename(project);
					}
				}));
				managementActions.addView(Ui.button(getContext(), "Duplicate", new OnClickListener() {
					@Override
					public void onClick(View v) {
						listener.onDuplicate(project);
					}
				}));
				card.addView(managementActions);
			}
			rows.addView(card);
		}
		if (projects.isEmpty()) {
			rows.addView(Ui.text(getContext(), "No recent projects. Create or import one to get started.", false));
		}
	}
}
