package ca.prepledger.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import ca.prepledger.util.PrepLedgerDialog;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class PrepListSectionController {
	
	@FXML private Label sectionTitle;
	@FXML private Label taskCountLabel;
	@FXML private ScrollPane tasksScrollPane;
	@FXML private VBox tasksVBox;
	@FXML private ProgressBar tasksCompletionBar;
	@FXML private Button addTaskButton;
	@FXML private Button expandSectionTasksButton;
	@FXML private TextField editSectionTextField;
	
	private List<PrepListItemController> tasks;
	private boolean isExpanded = false;
	

	@FXML
	private void initialize() {
		tasks = new ArrayList<>();
	}
	
	@FXML
	private void onAddTaskButtonClicked() throws IOException {
		FXMLLoader loader = new FXMLLoader(
				getClass().getResource("/fxml/prep-lists/PrepListItem.fxml"));
		Parent newTask = loader.load();
		PrepListItemController controller = loader.getController();
		
		controller.setOnDelete(this::removePrepListItem);
		controller.setOnTaskCompletedChanged(this::updateProgress);
		controller.setTaskChangedListener();
		
		ObservableList<Node> children = tasksVBox.getChildren();
		children.add(newTask);
		tasks.add(controller);
		
		// Update label
		updateTaskCountAndProgress();
		
		// Update maximum progress
	}
	
	/**
	 * Set the tasks vbox to be visible and managed, set the expanded flag (which
	 * controls the rotation of the button).
	 */
	@FXML
	private void onExpandSectionTasksButtonClicked() {		
		isExpanded = !isExpanded;
		expandSectionTasksButton.setRotate(isExpanded ? 90.0 : -90.0);
		toggleChecklistVisible(isExpanded);
	}
	
	/**
	 * Clicking the label allows the user to edit the title of the section. It
	 * hides the section title label and shows the text field, populated with
	 * whatever text existed in the label previously.
	 */
	@FXML
	private void onSectionTitleClicked() {
		setEditingTitle(true);
		editSectionTextField.setText(sectionTitle.getText());	
		editSectionTextField.requestFocus();
		editSectionTextField.selectAll();
	}
	
	/**
	 * Fetch the text from the TextField, verify it, and set it as the new title
	 * for the section.
	 */
	@FXML
	private void onEditSectionTextFieldAction() {
		String newTitle = editSectionTextField.getText().trim();
		
		if (newTitle.isBlank()) {
			PrepLedgerDialog.showGenericInfo("Section names cannot be blank.");
			return;
		}
		
		sectionTitle.setText(newTitle);
		
		setEditingTitle(false);
	}
	
	/**
	 * Show either the section's label OR the TextField while the user is entering
	 * a new section title.
	 */
	private void setEditingTitle(boolean editing) {
		editSectionTextField.setVisible(editing);
		editSectionTextField.setManaged(editing);
		sectionTitle.setVisible(!editing);
		sectionTitle.setManaged(!editing);
	}
	
	/**
	 * Set PrepListSections to be collapsed (hidden) by default.
	 */
	public void setInitiallyCollapsed() {
		toggleChecklistVisible(isExpanded);
	}
	
	/**
	 * The text field that allows the user to edit the section name should be
	 * hidden by default.
	 */
	public void setTextFieldInitiallyHidden() {
		editSectionTextField.setVisible(false);
		editSectionTextField.setManaged(false);
	}

	/**
	 * Either show or hide the list of tasks that this section owns.
	 */
	private void toggleChecklistVisible(boolean visible) {
		tasksScrollPane.setVisible(visible ? true : false);
		tasksScrollPane.setManaged(visible ? true : false);
	}
	
	/**
	 * Callback for when a task is deleted; removes it from the list of controllers
	 * and its FXML from the vertical box.
	 */
	private void removePrepListItem(PrepListItemController controller) {
		tasks.remove(controller);
		tasksVBox.getChildren().remove(controller.getRoot());
		updateTaskCountAndProgress();
	}
	
	/**
	 * Updates the visible task counter for this section & updates the progress
	 * bar, as that may have changed the overall completion progress of the task
	 * list.
	 */
	private void updateTaskCountAndProgress() {
		taskCountLabel.setText(tasks.size() + " tasks");
		updateProgress();
	}
	
	/**
	 * Updates the progress bar with the updated completion status.
	 */
	private void updateProgress() {
		long completedTasks = tasks.stream()
				.filter(PrepListItemController::isMarkedCompleted)
				.count();
		
		int totalTasks = tasks.size();		
		double progress = totalTasks == 0 ? 0.0 : (double) completedTasks / totalTasks;		
		tasksCompletionBar.setProgress(progress);
	}
	
}
