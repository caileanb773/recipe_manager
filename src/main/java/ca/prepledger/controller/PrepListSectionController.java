package ca.prepledger.controller;

import java.util.ArrayList;
import java.util.List;

import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

public class PrepListSectionController {
	
	@FXML private Label sectionTitle;
	@FXML private Label taskCountLabel;
	@FXML private VBox tasksVBox;
	@FXML private ScrollPane tasksScrollPane;
	@FXML private ProgressBar tasksCompletionBar;
	@FXML private Button addTaskButton;
	@FXML private Button expandSectionTasksButton;
	
	private List<CheckBox> tasks;
	private boolean isExpanded = false;
	

	@FXML
	private void initialize() {
		tasks = new ArrayList<>();
	}
	
	@FXML
	private void onAddTaskButtonClicked() {
		CheckBox newTask = new CheckBox("test");	
		ObservableList<Node> children = tasksVBox.getChildren();
		children.add(newTask);
		tasks.add(newTask);
		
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
//		tasksVBox.setVisible(isExpanded ? true : false);
//		tasksVBox.setManaged(isExpanded ? true : false);
		tasksScrollPane.setVisible(isExpanded ? true : false);
		tasksScrollPane.setManaged(isExpanded ? true : false);
		
		System.out.println("Is visible: " + tasksScrollPane.isVisible());
		System.out.println("Is managed: " + tasksScrollPane.isManaged());
	}

}
