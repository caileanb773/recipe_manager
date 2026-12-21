package ca.prepledger.config;

import java.util.function.Consumer;

import ca.prepledger.model.IngredientUnit;

/**
 * Contents: Contains the configurable fields of the application. The Config
 * Manager will load a configuration from a .cfg file and return an AppConfig,
 * or will read the state of AppConfig and save it to a .cfg file.
 * 
 * @author Cailean Bernard
 * @since v0.1.0
 */
public class AppConfig {

	private Consumer<Theme> themeChangeListener;

	// Configurables
	private AppLanguage language;
	private RecipeDisplayType recipeDisplayType;
	private Theme theme;
	private boolean areTooltipsOn;
	private boolean isAutoBackupOn;
	private boolean rememberMe;
	private String email;
	private IngredientUnit preferredIngredientUnits;

	
	/**
	 * Default constructor sets default preferences. These can be changed by the
	 * user via 'settings' and will be overridden when the ConfigManager loads a 
	 * configuration from the config file.
	 */
	public AppConfig() {
		this.language = AppLanguage.ENGLISH;
		this.recipeDisplayType = RecipeDisplayType.GRID;
		this.theme = Theme.LIGHT;
		this.areTooltipsOn = true;
		this.isAutoBackupOn = true;
		this.rememberMe = false;
		this.email = "";
		this.preferredIngredientUnits = IngredientUnit.DECIMAL;
	}

	/**
	 * Parameterized constructor allows custom configuration to be loaded via the
	 * config manager.
	 */
	public AppConfig(
			AppLanguage language,
			RecipeDisplayType recipeDisplayType,
			Theme theme,
			boolean areTooltipsOn,
			boolean isAutoBackupOn,
			boolean rememberMe,
			String email,
			IngredientUnit preferredIngredientUnits) {
		this.language = language;
		this.recipeDisplayType = recipeDisplayType;
		this.theme = theme;
		this.areTooltipsOn = areTooltipsOn;
		this.isAutoBackupOn = isAutoBackupOn;
		this.rememberMe = rememberMe;
		this.email = email;
		this.preferredIngredientUnits = preferredIngredientUnits;
	}
	
	public void setThemeChangeListener(Consumer<Theme> listener) {
	    this.themeChangeListener = listener;
	}

	// Getters & Setters
	public AppLanguage getLanguage() {
		return language;
	}

	public void setLanguage(AppLanguage language) {
		this.language = language;
	}

	public RecipeDisplayType getRecipeDisplayType() {
		return recipeDisplayType;
	}

	public void setRecipeDisplayType(RecipeDisplayType recipeDisplayType) {
		this.recipeDisplayType = recipeDisplayType;
	}

	public Theme getTheme() {
		return theme;
	}

	public void setTheme(Theme theme) {
		this.theme = theme;
		
	    if (themeChangeListener != null) {
	        themeChangeListener.accept(theme);
	    }
	}

	public boolean areTooltipsOn() {
		return areTooltipsOn;
	}

	public void setTooltipsOn(boolean areTooltipsOn) {
		this.areTooltipsOn = areTooltipsOn;
	}
	
	/**
	 * Getter for isAutoBackupOn.
	 */
	public boolean isAutoBackupOn() {
		return isAutoBackupOn;
	}
	
	/**
	 * Setter for isAutoBackupOn.
	 */
	public void setAutoBackupOn(boolean isAutoBackupOn) {
		this.isAutoBackupOn = isAutoBackupOn;
	}
	
	public boolean isRememberingMe() {
		return rememberMe;
	}
	
	public void setRememberMe(boolean rememberMe) {
		this.rememberMe = rememberMe;
	}
	
	public String getEmail() {
		return email;
	}
	
	public void setEmail(String email) {
		this.email = email;
	}

	public IngredientUnit getPreferredIngredientUnits() {
		return preferredIngredientUnits;
	}
	
	public void setPreferredIngredientUnits(IngredientUnit preferredIngredientUnits) {
		this.preferredIngredientUnits = preferredIngredientUnits;
	}
	
}
