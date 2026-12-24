package ca.prepledger.controller;

import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ca.prepledger.model.preplist.PrepListTask;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.layout.BorderPane;

public class PrepListItemController {
	
	@FXML private BorderPane rootNode;
	@FXML private CheckBox prepListItemCheckbox;
	@FXML private Button prepListItemDelete;
	
	private PrepListTask task;
	private Consumer<PrepListItemController> onDelete;
	private Runnable onTaskCompletionChanged;
	private static final Logger logger = LoggerFactory.getLogger(PrepListItemController.class);
	
	
	@FXML
	private void initialize() {
		
	}
		
	@FXML
	private void onPrepListItemDeleteButtonClicked() {
		if (onDelete != null) {
			onDelete.accept(this);
		} else {
			logger.error("onPrepListItemDeleteButtonClicked(): onDelete consumer is null.");
		}
	}
	
	public void setOnDelete(Consumer<PrepListItemController> onDelete) {
		this.onDelete = onDelete;
	}
	
	public BorderPane getRoot() {
		return rootNode;
	}
	
	public void setOnTaskCompletedChanged(Runnable onTaskCompletionChanged) {
		this.onTaskCompletionChanged = onTaskCompletionChanged;
	}
	
	public void setTaskChangedListener() {
	    prepListItemCheckbox.selectedProperty().addListener(
	        (obs, oldValue, newValue) -> {
	            task.setCompleted(newValue);

	            if (onTaskCompletionChanged != null) {
	                onTaskCompletionChanged.run();
	            }
	        });
	}
	
	public boolean isMarkedCompleted() {
	    return task.isCompleted();
	}
	
	public void setTask(PrepListTask task) {
	    this.task = task;

	    prepListItemCheckbox.setSelected(task.isCompleted());
	}
	
	public PrepListTask getTask() {
	    return task;
	}

}
