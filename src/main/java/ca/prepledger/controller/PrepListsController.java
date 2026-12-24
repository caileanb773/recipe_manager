package ca.prepledger.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import ca.prepledger.config.AppConfig;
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
	private List<PrepListSectionController> sectionControllers;
	
	
	@FXML
	private void initialize() {
		sectionControllers = new ArrayList<>();
	}
	
	@FXML
	private void onAddSectionButtonClicked() throws IOException {
		FXMLLoader loader = new FXMLLoader(
				getClass().getResource("/fxml/prep-lists/PrepListSection.fxml"));
		Parent newSection = loader.load();
		PrepListSectionController controller = loader.getController();
		
		controller.setInitiallyCollapsed();
		controller.setTextFieldInitiallyHidden();
		
		sectionControllers.add(controller);
		
		ObservableList<Node> children = prepListsVBox.getChildren();
		children.add(newSection);
		
		IconManager.applyThemeToTree(newSection, appConfig.getTheme(), null);
	}
	
	public void setAppConfig(AppConfig appConfig) {
		this.appConfig = appConfig;
	}
	
	public void test() {
		System.out.println("Total controllers: " + sectionControllers.size());
	}
	
}
