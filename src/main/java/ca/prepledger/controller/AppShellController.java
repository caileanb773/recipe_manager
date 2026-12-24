package ca.prepledger.controller;

import java.io.IOException;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ca.prepledger.config.AppConfig;
import ca.prepledger.config.Configurable;
import ca.prepledger.config.Theme;
import ca.prepledger.model.Recipe;
import ca.prepledger.navigation.ContextArea;
import ca.prepledger.navigation.NavigationHandler;
import ca.prepledger.service.RecipeAPIService;
import ca.prepledger.service.RecipeChangeListener;
import ca.prepledger.service.RecipeService;
import ca.prepledger.session.ConnectionManager;
import ca.prepledger.session.ConnectionStatus;
import ca.prepledger.session.SessionHandler;
import ca.prepledger.session.UserSession;
import ca.prepledger.util.IconManager;
import ca.prepledger.util.PrepLedgerDialog;
import javafx.beans.property.ObjectProperty;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.BorderPane;

/**
 * Contents: Main controller which controls fxml loading application-wide. Also
 * handles dependency injection for controllers of those fxml pages.
 * 
 * @author Cailean Bernard
 * @since v0.1.0
 */
public class AppShellController implements NavigationHandler, Configurable, RecipeChangeListener {

	@FXML private BorderPane appShell;

	private ContextArea currentContextArea;
	private AppConfig appConfig;
	private UserSession currentSession;
	private ConnectionManager connectionManager;
	private RecipeService recipeService;
	private SessionHandler sessionHandler;
	private boolean isRecipeListCached;
	private boolean shouldRefreshRecipes;
	private static final Logger logger = LoggerFactory.getLogger(AppShellController.class);

	// managed views
	private Parent recipeList;
	private Parent prepListsView;

	// managed controllers
	private RecipeListController recipeListController;
	private SidebarController sidebarController;
	private NewRecipeController newRecipeController;
	private SettingsController settingsController;
	private PrepListsController prepListsController;
	
	
	@FXML
	private void initialize() {
		isRecipeListCached = false;
		shouldRefreshRecipes = true;
		currentContextArea = ContextArea.RECIPES;
	}

	/**
	 * Initialize recipe service and its dependencies. This has to be deferred
	 * until after initialize() since at that point in the call stack, we have
	 * not yet injected ConnectionManager as a dependency and RecipeService 
	 * needs a reference to that class.
	 * 
	 * @since v0.1.3
	 */
	public void initializeRecipeService() {
		recipeService = new RecipeService(
				connectionManager,
				new RecipeAPIService());
		recipeService.registerRecipeChangeListener(this);
	}

	public void populateInitialWindow() {
		loadSidebar();
		loadDefaultContextArea();
	}

	private void loadSidebar() {
		try {
			FXMLLoader loader = new FXMLLoader(
					getClass().getResource("/fxml/sidebar/Sidebar.fxml")
					);

			Parent sidebar = loader.load();

			sidebarController = loader.getController();
			sidebarController.setConnectionManager(connectionManager);
			sidebarController.setNavigationHandler(this);
			sidebarController.cacheButtons();
			sidebarController.setUserProfileDetails(currentSession);

			appShell.setLeft(sidebar);

			// Highlight the "Recipes" Sidebar nav button
			sidebarController.setInitialScreenNavButtonSelected();

		} catch (IOException e) {
			logger.error("loadSidebar(): IOException caught while loading Sidebar.fxml: {}", e);
		}
	}

	private void loadDefaultContextArea() {
		try {
			showRecipes();
		} catch (IOException e) {
			logger.error("loadDefaultContextArea(): IOException caught during showRecipes(): {}", e);
		}
	}

	public void initializeThemeDependencies() {
		appConfig.setThemeChangeListener(this::applyTheme);
	}

	/**
	 * Method that fires when buttons on the sidebar are clicked. The AppShell 
	 * needs to know when this happens so it can change the FXML displayed in
	 * its `Center` BorderPane area.
	 */
	@Override
	public void navigateTo(ContextArea contextArea) throws IOException {
		
		// early return
		if (currentContextArea == contextArea) {
			return;
		}

		// check if the current view cares about unsaved changes
		if (currentContextArea == ContextArea.ADD_RECIPE) {
			if (newRecipeController != null) {
				if (!newRecipeController.canNavigateAway()) {
					return;
				}
			} else {
				logger.warn("navigateTo(): newRecipeController == null.");
			}
		} else if (currentContextArea == ContextArea.SETTINGS) {
			if (settingsController != null) {
				if (!settingsController.canNavigateAway()) {
					return;
				}
			} else {
				logger.warn("navigateTo(): newRecipeController == null.");
			}
		}

		if (recipeListController != null && currentContextArea == ContextArea.RECIPES) {
			recipeListController.resetSearchFilter();
		}

		// update the ref to the current context area
		currentContextArea = contextArea;

		switch (contextArea) {
		case RECIPES:
			showRecipes();
			break;

		case SETTINGS:
			showSettings();
			break;

		case IMPORT_EXPORT:
			showImportExport();
			break;

		case NOTIFICATIONS:
			showNotifications();
			break;

		case PREP_LISTS:
			showPrepLists();
			break;

		case ADD_RECIPE:
			showAddRecipe();
			break;

		case COSTING:
			showCosting();
			break;

		case EDIT_RECIPE:
			logger.error("navigateTo(): Tried to navigate to EDIT_RECIPE without an associated Recipe object.");
			break;

		case VIEW_RECIPE:
			logger.error("navigateTo(): Tried to navigate to VIEW_RECIPE without an associated Recipe object.");
			break;

		default:
			break;			
		}		

		if (sidebarController != null) {
			sidebarController.setActiveButtonStyling(contextArea.toString().toLowerCase());			
		}
	}

	@Override
	public void navigateTo(ContextArea contextArea, Recipe recipe) throws IOException {
		if (currentContextArea == contextArea) {
			return;
		}

		if (currentContextArea == ContextArea.RECIPES) {
			recipeListController.resetSearchFilter();
		}

		currentContextArea = contextArea;

		switch (contextArea) {
		case EDIT_RECIPE:
			showEditRecipe(recipe);
			break;
		case VIEW_RECIPE:
			showViewRecipe(recipe);
			break;
		case RECIPES:
			removeRecipeFromRecipeViewContext(recipe);
			break;
		default:
			logger.error("navigateTo(Recipe recipe): Tried to navigate to a page with a recipe that doesn't require a recipe object.");
			break;
		}

		if (sidebarController != null) {
			sidebarController.setActiveButtonStyling(contextArea.toString().toLowerCase());			
		}
	}

	private void showRecipes() throws IOException {
		/* Only initialize the recipelist controller once. This way we can keep
		 * the reference and don't have to re-create all the recipe FXML cards,
		 * which is slow and costly. */
		if (!isRecipeListCached) {
			FXMLLoader loader = new FXMLLoader(
					getClass().getResource("/fxml/recipes/RecipeList.fxml")
					);

			recipeList = loader.load();
			recipeListController = loader.getController();
			recipeListController.setNavigationHandler(this);
			recipeListController.setAppConfig(appConfig);
			recipeListController.initializeViewingMode();
			recipeListController.initializeSearchField();
			recipeListController.setRecipeService(recipeService);
			recipeListController.setSession(currentSession);			

			isRecipeListCached = true;
		}

		appShell.setCenter(recipeList);
		IconManager.applyThemeToTree(recipeList, appConfig.getTheme(), null);

		if (shouldRefreshRecipes) {
			recipeListController.refreshDisplayedRecipes();	
			shouldRefreshRecipes = false;
		}
	}

	private void showCosting() throws IOException {
		Parent costing = FXMLLoader.load(
				getClass().getResource("/fxml/costing/Costing.fxml")
				);

		appShell.setCenter(costing);
	}

	private void showSettings() throws IOException {
		FXMLLoader loader = new FXMLLoader(
				getClass().getResource("/fxml/settings/Settings.fxml"));

		Parent settings = loader.load();
		SettingsController controller = loader.getController();
		
		settingsController = controller;

		// Inject dependency to appconfig
		controller.setAppConfig(appConfig);

		// Initialize
		controller.setSettingsFieldsFromConfig();
		controller.resetUnsavedChanges();
		controller.setVersionLabel();
		controller.setSessionHandler(sessionHandler);

		appShell.setCenter(settings);
		IconManager.applyThemeToTree(settings, appConfig.getTheme(), null);
	}

	private void showImportExport() throws IOException {
		FXMLLoader loader = new FXMLLoader(
				getClass().getResource("/fxml/import-export/ImportExport.fxml"));

		Parent importExport = loader.load();

		ImportExportController controller = loader.getController();

		// Dependency injections
		controller.setRecipeService(recipeService);
		controller.setUserSession(currentSession);

		appShell.setCenter(importExport);
		IconManager.applyThemeToTree(importExport, appConfig.getTheme(), null);
	}

	private void showNotifications() throws IOException {
		Parent notifications = FXMLLoader.load(
				getClass().getResource("/fxml/notifications/Notifications.fxml")
				);

		appShell.setCenter(notifications);
	}

	private void showPrepLists() throws IOException {
	    if (prepListsController == null) {
	        FXMLLoader loader = new FXMLLoader(
	            getClass().getResource("/fxml/prep-lists/PrepLists.fxml"));

	        prepListsView = loader.load();
	        prepListsController = loader.getController();

	        prepListsController.setAppConfig(appConfig);
	    }

	    prepListsController.populateSectionsFromModels();

	    appShell.setCenter(prepListsView);
	    IconManager.applyThemeToTree(prepListsView, appConfig.getTheme(), null);
	}

	private void showAddRecipe() throws IOException {
		FXMLLoader loader = new FXMLLoader(
				getClass().getResource("/fxml/recipes/NewRecipe.fxml"));

		Parent addRecipe = loader.load();

		// Register this class as the RecipeList's navigation handler
		NewRecipeController controller = loader.getController();

		newRecipeController = controller;

		// inject dependencies
		injectNewRecipeControllerDependencies(controller);

		// start with a blank ingredientrow
		if (appConfig.areTooltipsOn()) {
			controller.setRecipeTooltips();
			controller.addNewIngredientRow(true);
		} else {
			controller.addNewIngredientRow(false);
		}

		appShell.setCenter(addRecipe);
		IconManager.applyThemeToTree(addRecipe, appConfig.getTheme(), null);
	}

	private void showEditRecipe(Recipe recipe) throws IOException {
		FXMLLoader loader = new FXMLLoader(
				getClass().getResource("/fxml/recipes/NewRecipe.fxml"));

		Parent addRecipe = loader.load();

		// Register this class as the RecipeList's navigation handler
		NewRecipeController controller = loader.getController();
		injectNewRecipeControllerDependencies(controller);
		controller.setRecipeToEdit(recipe);

		// Inject dependencies
		controller.setRecipeService(recipeService);

		appShell.setCenter(addRecipe);
		IconManager.applyThemeToTree(addRecipe, appConfig.getTheme(), null);
	}

	private void injectNewRecipeControllerDependencies(NewRecipeController controller) {
		controller.initializeChangeListeners();
		controller.setNavigationHandler(this);
		controller.setRecipeService(recipeService);
		controller.setAppConfig(appConfig);
		controller.setCurrentSession(currentSession);
	}

	private void showViewRecipe(Recipe recipe) throws IOException {
		FXMLLoader loader = new FXMLLoader(
				getClass().getResource("/fxml/recipes/RecipeView.fxml"));

		Parent viewRecipe = loader.load();

		// Register this class as the RecipeList's navigation handler
		RecipeViewController controller = loader.getController();
		controller.setNavigationHandler(this);
		controller.setAppConfig(appConfig);
		controller.setRecipeToView(recipe);
		controller.populateOverview();
		controller.setScaleProperties();

		appShell.setCenter(viewRecipe);
		IconManager.applyThemeToTree(viewRecipe, appConfig.getTheme(), null);
	}

	/** 
	 * This method is called from within the RecipeView.fxml context, when the
	 * user clicks "Remove Recipe" and confirms their choice. The recipe is
	 * removed from the repository, and the user must be navigated back to
	 * RecipeList.fxml, as the recipe they were viewing is no longer valid.
	 * 
	 * Fetches the currently viewed recipe from the 
	 * 
	 * @since 0.1.2
	 */
	public void removeRecipeFromRecipeViewContext(Recipe recipe) throws IOException {
		Task<Void> task = new Task<>() {
			@Override
			protected Void call() throws Exception {
				recipeService.removeRecipe(currentSession, recipe);
				return null;
			}
		};

		task.setOnSucceeded(event -> {
			try {
				showRecipes();
			} catch (IOException e) {
				logger.error("call(), showRecipes(): IOException encountered: {}", e);
			}

		});

		task.setOnFailed(event -> {
			logger.error("Failed to delete recipe from backend.",
					task.getException());

			PrepLedgerDialog.showRecipeBackendActionFailedDialog(
					task.getException().getMessage(),
					"delete");
		});

		Thread thread = new Thread(task, "recipe-delete");
		thread.setDaemon(true);
		thread.start();
	}

	@Override
	public void onRecipesChanged() {
		shouldRefreshRecipes = true;
	}

	public void applyTheme(Theme theme) {
		String stylesheet = switch (theme) {
		case LIGHT -> "/css/theme.css";
		case DARK -> "/css/theme-midnight.css";
		};

		logger.info("Switching theme to: {}", theme);

		var scene = appShell.getScene();

		if (scene == null) {
			return;
		}

		scene.getStylesheets().removeIf(s ->
		s.contains("/css/theme.css") ||
		s.contains("/css/theme-midnight.css")
				);

		var resource = getClass().getResource(stylesheet);

		if (resource == null) {
			throw new IllegalStateException(
					"Theme stylesheet not found: " + stylesheet
					);
		}

		scene.getStylesheets().add(resource.toExternalForm());

		appShell.applyCss();
		appShell.requestLayout();
		IconManager.applyThemeToTree(appShell, theme, appShell.getLeft());
	}

	public ContextArea getCurrentContextArea() {
		return this.currentContextArea;
	}	

	@Override
	public void setAppConfig(AppConfig appConfig) {
		this.appConfig = appConfig;
	}

	public void setCurrentSession(UserSession currentSession) {
		this.currentSession = currentSession;
		getRecipesAsync();
	}

	private void getRecipesAsync() {
		if (currentSession != null) {
			Task<List<Recipe>> task = new Task<>() {
				@Override
				protected List<Recipe> call() throws Exception {
					return recipeService.getAllRecipes(currentSession);
				}
			};

			// XXX this currently queries the backend for recipes twice.
			task.setOnSucceeded(event -> {
				recipeService.addRecipes(task.getValue());
				recipeListController.refreshDisplayedRecipes();
				shouldRefreshRecipes = false;
			});

			task.setOnFailed(event -> {
				logger.error("Failed to fetch recipes from backend.",
						task.getException());
				PrepLedgerDialog.showRecipeBackendActionFailedDialog(
						task.getException().getMessage(), "fetch");
			});

			Thread thread = new Thread(task, "recipe-fetch");
			thread.setDaemon(true);
			thread.start();
		}
	}

	public void setSessionHandler(SessionHandler sessionHandler) {
		this.sessionHandler = sessionHandler;
	}

	/**
	 * DI setter for ConnectionManager.
	 * 
	 * @since v0.1.3
	 */
	public void setConnectionManager(ConnectionManager connectionManager) {
		this.connectionManager = connectionManager;
	}

	public void setConnectionStatus(
			ObjectProperty<ConnectionStatus> status) {
		this.connectionManager.connectionStatusProperty().set(status.get());
	}

}
