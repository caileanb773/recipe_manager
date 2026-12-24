package ca.prepledger.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import ca.prepledger.config.AppConfig;
import ca.prepledger.model.preplist.PrepListSection;
import ca.prepledger.util.IconManager;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;

public class PrepListsController {
	
	@FXML private Button addSectionButton;
	@FXML private VBox prepListsVBox;
	
	private AppConfig appConfig;
	private List<PrepListSection> sections;
	
	@FXML
	private void initialize() {
		sections = new ArrayList<>();
	}
	
	@FXML
	private void onAddSectionButtonClicked() throws IOException {
		addNewGenericSection();
	}
	
	/**
	 * Adds a new generic 'Section' UI element; 'Sections' are representations of
	 * each station in a typical restaurant 'brigade' system. Each section has
	 * a name and a collection of tasks that it is assigned/assigns to itself
	 * and should ideally be completed during the day. 
	 */
	private void addNewGenericSection() throws IOException {
	    PrepListSection section = new PrepListSection();
	    section.setName("New Section");

	    sections.add(section);
	    addSection(section);
	}
	
	/**
	 * Adds a section to the list from a pre-existing 'section' object; used when
	 * the parent controller is loading data that already exists in this session.
	 */
	private void addSection(PrepListSection section) throws IOException {
	    FXMLLoader loader = new FXMLLoader(
	        getClass().getResource("/fxml/prep-lists/PrepListSection.fxml"));

	    Parent newSection = loader.load();
	    PrepListSectionController controller = loader.getController();

	    controller.setSection(section);
	    controller.setInitiallyCollapsed();
	    controller.setTextFieldInitiallyHidden();
	    controller.populateTasksFromModels();

	    prepListsVBox.getChildren().add(newSection);

	    IconManager.applyThemeToTree(newSection, appConfig.getTheme(), null);
	}
	
	/**
	 * Creates the session UI objects from the internal 'sections' List.
	 */
	public void populateSectionsFromModels() throws IOException {
	    prepListsVBox.getChildren().clear();

	    for (PrepListSection section : sections) {
	        addSection(section);
	    }
	}
	
	/**
	 * Dependency Injection method for AppConfig.
	 */
	public void setAppConfig(AppConfig appConfig) {
		this.appConfig = appConfig;
	}

}
