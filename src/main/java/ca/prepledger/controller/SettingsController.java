package ca.prepledger.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ca.prepledger.app.AppInfo;
import ca.prepledger.config.AppConfig;
import ca.prepledger.config.AppLanguage;
import ca.prepledger.config.Configurable;
import ca.prepledger.config.RecipeDisplayType;
import ca.prepledger.config.Theme;
import ca.prepledger.session.SessionHandler;
import ca.prepledger.util.PrepLedgerDialog;
import ca.prepledger.util.PrepLedgerDialog.Choice;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;

/**
 * Controller class which handles input from the view and delegates actions.
 * 
 * @author Cailean Bernard
 * @since v0.1.0
 */
public class SettingsController implements Configurable {

	@FXML private ComboBox<String> languageComboBox;
	@FXML private ComboBox<String> recipeViewComboBox;
	@FXML private RadioButton themeLightRadioButton;
	@FXML private RadioButton themeDarkRadioButton;
	@FXML private CheckBox toolTipsCheckbox;
	@FXML private Label versionLabel;
	@FXML private Button logoutButton;
	@FXML private Label savedConfirmation;
	@FXML private CheckBox autoBackupCheckbox;
	@FXML private Button autoBackupHelpButton;
	
	private SessionHandler sessionHandler;
	private AppConfig appConfig;
	private boolean hasUnsavedChanges = false;
	private static final Logger logger = LoggerFactory.getLogger(SettingsController.class);

	@FXML
	private void initialize() {
		setLanguageComboBoxItems();
		setViewStyleComboBoxItems();
		initializeChangeListeners();
	}

	/**
	 * Translates the current status of fields in the injected AppConfig to their
	 * representation as JavaFX components; ComboBoxes, CheckBoxes, etc.
	 * 
	 * This ensures the user is viewing an accurate representation of what exists
	 * in AppConfig.
	 */
	public void setSettingsFieldsFromConfig() {
		languageComboBox.setValue(capitalize(appConfig.getLanguage().toString()));
		recipeViewComboBox.setValue(capitalize(appConfig.getRecipeDisplayType().toString()));
		if (appConfig.getTheme().equals(Theme.LIGHT)) {
			selectLightThemeRadioButton();
			deselectDarkThemeRadioButton();
		} else {
			selectDarkThemeRadioButton();
			deselectLightThemeRadioButton();
		}

		toolTipsCheckbox.setSelected(appConfig.areTooltipsOn() ? true : false);
		autoBackupCheckbox.setSelected(appConfig.isAutoBackupOn() ? true : false);
	}
	
	private void initializeChangeListeners() {
		languageComboBox.valueProperty().addListener((obs, oldVal, newVal) -> {
			hasUnsavedChanges = true;
		});
		
		recipeViewComboBox.valueProperty().addListener((obs, oldVal, newVal) -> {
			hasUnsavedChanges = true;
		});
	}

	private String capitalize(String str) {
		if (str == null || str.isEmpty()) {
			return str;
		}

		return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
	}

	private void deselectLightThemeRadioButton() {
		themeLightRadioButton.setSelected(false);
	}

	private void deselectDarkThemeRadioButton() {
		themeDarkRadioButton.setSelected(false);
	}

	private void selectLightThemeRadioButton() {
		themeLightRadioButton.setSelected(true);
	}

	private void selectDarkThemeRadioButton() {
		themeDarkRadioButton.setSelected(true);
	}
	
	public Theme getSelectedTheme() {
		if (themeDarkRadioButton.isSelected()) {
			return Theme.DARK;
		} else if (themeLightRadioButton.isSelected()) {
			return Theme.LIGHT;
		}
		
		logger.warn("getSelectedTheme(): Returned an unexpected theme.");
		return Theme.LIGHT;
	}

	@FXML
	private void onLanguageSelected() {
		PrepLedgerDialog.showUnimplementedFeatureDialog();
	}

	@FXML
	private void onRecipeViewStyleSelected() {
		
	}

	@FXML
	private void onDarkRadioButtonClicked() {
		hasUnsavedChanges = true;
		deselectLightThemeRadioButton();
	}

	@FXML
	private void onLightRadioButtonClicked() {
		hasUnsavedChanges = true;
		deselectDarkThemeRadioButton();
	}

	@FXML
	private void onTooltipsCheckboxClicked() {
		hasUnsavedChanges = true;
	}
	
	/**
	 * Click handler for auto-backup feature.
	 */
	@FXML
	private void onAutoBackupCheckboxClicked() {
		hasUnsavedChanges = true;
	}
	
	@FXML
	private void onAutoBackupHelpButtonClicked() {
		PrepLedgerDialog.showAutoBackupHelpDialog();
	}
	
	@FXML
	private void onLogoutBtnClicked() {
		if (hasUnsavedChanges) {
			Choice choice = PrepLedgerDialog.showGenericConfirmationDialog(
					"Are you sure? You have unsaved changes.", "Confirm");
			
			if (choice == Choice.CONFIRM) {
				logout();
			}
		} else {
			PrepLedgerDialog.Choice choice = PrepLedgerDialog.confirmLogout();
			
			if (choice.equals(PrepLedgerDialog.Choice.CANCEL)) {
				return;
			}
			logout();			
		}
	}

	@FXML
	private void setLanguageComboBoxItems() {
		ObservableList<String> items = languageComboBox.getItems();
		items.add("English");
		items.add("French");
	}

	@FXML
	private void setViewStyleComboBoxItems() {
		ObservableList<String> items = recipeViewComboBox.getItems();
		items.add("Grid");
		items.add("List");
	}

	@FXML
	private void onSaveButtonClicked() {
		saveSettings();
	}
	
	private void logout() {		
		// Log out
		sessionHandler.onLogout();
	}
	
	/**
	 * Retrieve values from JavaFX components and set those values in the injected
	 * config.
	 */
	public void saveSettings() {
		AppLanguage language = AppLanguage.valueOf(
				languageComboBox.getValue().toUpperCase());
		RecipeDisplayType recipeDisplayType = RecipeDisplayType.valueOf(
				recipeViewComboBox.getValue().toUpperCase());
		Theme theme = getSelectedTheme();
		boolean areToolTipsEnabled = toolTipsCheckbox.isSelected();
		boolean isAutoBackupOn = autoBackupCheckbox.isSelected();
		
		appConfig.setLanguage(language);
		appConfig.setRecipeDisplayType(recipeDisplayType);
		appConfig.setTheme(theme);
		appConfig.setTooltipsOn(areToolTipsEnabled);
		appConfig.setAutoBackupOn(isAutoBackupOn);
		
		savedConfirmation.setText("Saved!");
	}
	
	/**
	 * Called when fxml
	 */
	public void resetUnsavedChanges() {
		hasUnsavedChanges = false;
	}
	
	public void setVersionLabel() {
		versionLabel.setText("PrepLedger version " + AppInfo.VERSION);
	}

	@Override
	public void setAppConfig(AppConfig appConfig) {
		this.appConfig = appConfig;
	}
	
	public void setSessionHandler(SessionHandler sessionHandler) {
		this.sessionHandler = sessionHandler;
	}
	
}
