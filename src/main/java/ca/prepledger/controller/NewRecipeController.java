package ca.prepledger.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ca.prepledger.config.AppConfig;
import ca.prepledger.config.Configurable;
import ca.prepledger.model.Ingredient;
import ca.prepledger.model.Recipe;
import ca.prepledger.navigation.ContextArea;
import ca.prepledger.navigation.Navigable;
import ca.prepledger.navigation.NavigationHandler;
import ca.prepledger.navigation.UnsavedChangesHandler;
import ca.prepledger.service.RecipeService;
import ca.prepledger.session.UserSession;
import ca.prepledger.util.IconManager;
import ca.prepledger.util.PrepLedgerDialog;
import ca.prepledger.util.PrepLedgerDialog.Choice;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

/**
 * Controller class which handles input from the view and delegates actions.
 * 
 * @author Cailean Bernard
 * @since v0.1.0
 */
public class NewRecipeController implements Navigable, Configurable, UnsavedChangesHandler {

	@FXML private BorderPane rootPane;
	@FXML private Button cancelButton;
	@FXML private Button saveRecipeButton;
	@FXML private Button addIngredientButton;
	@FXML private TextField recipeTitleField;
	@FXML private TextField recipeTagsField;
	@FXML private TextArea instructionsTextArea;
	@FXML private VBox ingredientsVBox;
	@FXML private Button navBackButton;
	@FXML private Label recipeCardHeader;

	private NavigationHandler navigationHandler;
	private List<IngredientRowController> ingredientRowControllers = new ArrayList<>();
	private RecipeService recipeService;
	private boolean editMode = false;
	private Recipe currentRecipe;	
	private AppConfig appConfig;
	private UserSession currentSession;
	private boolean userHasUnsavedChanges = false;
	private boolean initializing = true;
	private boolean addingFirstIngredientRow = true;
	private static final Logger logger = LoggerFactory.getLogger(NewRecipeController.class);

	@FXML
	private void initialize() {
		Platform.runLater(() -> recipeTitleField.requestFocus());
		
        rootPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                KeyCombination shortcut = new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN);
                newScene.getAccelerators().put(shortcut, this::onSaveRecipeButtonClicked);
            }
        });
	}
	
	public void initializeChangeListeners() {
		recipeTitleField.textProperty().addListener(
				(obs, oldValue, newValue) -> {
					if (!initializing) {
						userHasUnsavedChanges = true;
					}
				}
				);

		recipeTagsField.textProperty().addListener(
				(obs, oldValue, newValue) -> {
					if (!initializing) {
						userHasUnsavedChanges = true;
					}
				}
				);

		instructionsTextArea.textProperty().addListener(
				(obs, oldValue, newValue) -> {
					if (!initializing) {
						userHasUnsavedChanges = true;
					}
				}
				);

		// done initializing
		initializing = false;
	}
	
	public void initializeSaveShortcut() {
		KeyCombination saveCombo = new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN);
		Scene scene = saveRecipeButton.getScene();
		scene.getAccelerators().put(saveCombo, () -> {
		    onSaveRecipeButtonClicked();
		});
	}

	@FXML
	public void onNavBackButtonClicked() {
		if (canNavigateAwayAfterConfirmingUnsavedChanges()) {
			userHasUnsavedChanges = false; // XXX Hacky, prevents double-confirm dialogs
			goBackToRecipesList();
		}
	}

	/**
	 * Check for unsaved changes, ask user to confirm that they don't care if
	 * they lose changes, and when confirmation is received, go back to the 
	 * recipes list view.
	 */
	@FXML
	public void onCancelButtonClicked() {
		if (canNavigateAwayAfterConfirmingUnsavedChanges()) {
			userHasUnsavedChanges = false; // XXX Hacky, prevents double-confirm dialogs
			goBackToRecipesList();
		}
	}

	/**
	 * Checks the unsaved changes flag to see if there are any modifications to
	 * this recipe since it was opened for creating/editing. If there are unsaved
	 * changes, display a confirmation dialog asking user to confirm they would
	 * like to discard changes.
	 * 
	 * @return True to discard changes, false to stay in this view.
	 */
	private boolean canNavigateAwayAfterConfirmingUnsavedChanges() {	
		if (userHasUnsavedChanges) {
			Choice choice = PrepLedgerDialog.showGenericConfirmationDialog(
					"Are you sure? This recipe has unsaved changes.",
					"Confirm");

			if (choice == Choice.CONFIRM) {
				return true;
			} else {
				return false;
			}
		} else {
			return true;			
		}
	}

	/**
	 * Save button will navigate back to the "Recipe List" view, unless the user
	 * has some unsaved changes (dictated by the flag).
	 */
	@FXML
	public void onSaveRecipeButtonClicked() {
		List<Ingredient> ingredients = new ArrayList<>();
		List<String> errors = new ArrayList<>();
		boolean isRecipeValid = false;
		boolean doesRecipeHaveTitle = false;
		boolean areIngredientFieldsValid = false;

		// Check that user entered a recipe title	
		doesRecipeHaveTitle = hasUserEnteredRecipeTitle();

		String lastIngredient = "";

		// Fetch ingredients
		try {

			for (IngredientRowController c : ingredientRowControllers) {
				lastIngredient = c.getIngredientName();
				ingredients.add(c.getIngredient());
			}

		} catch (NumberFormatException e) {
			PrepLedgerDialog.showInvalidRecipeDialog(
					"Invalid amount for ingredient " + lastIngredient);
			logger.info("onSaveRecipeButtonClicked(): "
					+ "Invalid amount detected for ingredient {}.", lastIngredient);
			return;
		}

		// Validate ingredients
		errors = areIngredientsValid(ingredients);

		// If no errors from ingredient field validation, then all ingredients are good
		areIngredientFieldsValid = errors.isEmpty();

		// At this point, determine if the recipe is valid. if not, show error
		isRecipeValid = (doesRecipeHaveTitle && areIngredientFieldsValid);

		// The recipe is invalid for some reason. Could be no title, malformed ingredients, or both.
		if (!isRecipeValid) {
			StringBuilder message = new StringBuilder();

			if (!doesRecipeHaveTitle) {
				message.append("• ").append("Please enter a recipe title.\n");
			}

			if (!areIngredientFieldsValid) {
				for (String e : errors) {
					message.append("• ").append(e).append("\n");
				}
			}			

			PrepLedgerDialog.showRecipeSaveFailureDialog(message.toString());

			logger.info("onSaveRecipeButtonClicked(): Cannot save invalid recipe.");
			return;
		}

		// Construct Recipe object
		Recipe newRecipe = constructRecipeFromRemainingFields(ingredients);
		
		/* Disable the "Save Recipe" button while the save Task is running; the
		 * button will be re-enabled whether the Task succeeded or not. */
		saveRecipeButton.setDisable(true);

		// propogate recipe to recipeservice
		if (editMode) {
			// need to preserve existing id
			newRecipe.setId(currentRecipe.getId());	    
			int recipeIndex = recipeService.getRecipeIndex(currentRecipe);

			Task<Recipe> task = new Task<>() {
				@Override
				protected Recipe call() throws Exception {
					return recipeService.updateRecipe(
							currentSession, newRecipe, recipeIndex);
				}
			};

			task.setOnSucceeded(event -> {
				saveRecipeButton.setDisable(false);
				userHasUnsavedChanges = false;
				goBackToRecipesList();
			});

			task.setOnFailed(event -> {
				saveRecipeButton.setDisable(false);
				logger.error("Failed to update recipe on backend: {}", task.getException());
				PrepLedgerDialog.showRecipeBackendActionFailedDialog(
						task.getException().getMessage(),
						"update");
			});

			Thread thread = new Thread(task, "recipe-update");
			thread.setDaemon(true);
			thread.start();

			return;
		} else {
			Task<Recipe> task = new Task<>() {
				@Override
				protected Recipe call() throws Exception {
					return recipeService.createRecipe(currentSession, newRecipe);
				}			
			};

			task.setOnSucceeded(e -> {
				saveRecipeButton.setDisable(false);
				userHasUnsavedChanges = false;
				goBackToRecipesList();
			});

			task.setOnFailed(e -> {
				saveRecipeButton.setDisable(false);
				logger.error("Failed to create recipe on backend: {}", task.getException());
				PrepLedgerDialog.showRecipeBackendActionFailedDialog(
						task.getException().getMessage(),
						"create");
			});

			Thread thread = new Thread(task, "recipe-create");
			thread.setDaemon(true);
			thread.start();
			return;
		}
	}

	@FXML
	public void onAddIngredientButtonClicked() {
		try {
			addNewIngredientRow(appConfig.areTooltipsOn() ? true : false);
			if (addingFirstIngredientRow) {
				userHasUnsavedChanges = true;
				addingFirstIngredientRow = false;
			}
		} catch (IOException e) {
			logger.error("onAddIngredientButtonClicked(): IOException encountered: {}", e);
		}
	}

	/**
	 * Sets the 'Current Recipe' to the one the user wishes to edit. Since this
	 * is a shared controller (both 'New' and 'Edit' recipe functionality is
	 * present), the controller distinguishes if it is in 'Edit' mode. If it is,
	 * then this method must be called to set the recipe to edit.
	 * 
	 * Sets the fields of the recipe (title, directions, tags, and all ingredients)
	 * and then resets the 'userHasUnsavedChanges' flag.
	 * 
	 * @param recipe - The recipe that the user is trying to edit.
	 */
	public void setRecipeToEdit(Recipe recipe) {
		this.currentRecipe = recipe;
		editMode = true;

		populateFields(recipe);
		recipeCardHeader.setText("Edit Recipe");
		
		/* Fix for user being prompted to proceed with unsaved changes even if 
		 * no changes were made */
		userHasUnsavedChanges = false;
	}

	private void populateFields(Recipe recipe) {
		recipeTitleField.setText(recipe.getTitle());
		instructionsTextArea.setText(recipe.getDirections());

		// Manage tags
		String tagsStr = null;
		List<String> tags = recipe.getTags();

		if (!tags.isEmpty()) {
			StringBuilder sb = new StringBuilder();

			for (String tag : tags) {
				if (sb.length() > 0) {
					sb.append(", ");
				}

				sb.append(tag);
			}

			tagsStr = sb.toString();
		}

		recipeTagsField.setText(tagsStr);

		// Add new ingredientrow.fxml for each ingredient
		for (Ingredient ing : recipe.getIngredients()) {
			try {
				addNewIngredientRow(ing);
			} catch (IOException e) {
				logger.error("populateFields(): IOException encountered: {}", e);
			}
		}
	}

	private void goBackToRecipesList() {
		try {
			navigationHandler.navigateTo(ContextArea.RECIPES);
		} catch (IOException e) {
			logger.error("goBackToRecipesList(): IOException encountered: {}", e);
		}
	}

	public void addNewIngredientRow(boolean withPromptText) throws IOException {
		FXMLLoader loader = new FXMLLoader(
				getClass().getResource("/fxml/recipes/IngredientRow.fxml"));
		Parent ingredientRow = loader.load();
		IngredientRowController controller = loader.getController();
		IconManager.applyThemeToTree(ingredientRow, appConfig.getTheme(), null);


		// Keep track of the row's controller
		ingredientRowControllers.add(controller);

		// Wire the callback for when row's delete button is pressed
		controller.setOnDelete(this::removeIngredientRow);
		controller.setOnIngredientChanged(() -> userHasUnsavedChanges = true);
		controller.enableChangeTracking();

		// Add at 2nd last index so "Add Ingredient" button is last
		ObservableList<Node> children = ingredientsVBox.getChildren();
		children.add(children.size() - 1, ingredientRow);

		if (withPromptText) {
			controller.setDefaultPromptText();
		}

		// Request focus in the "name" field
		controller.requestFocusInNameTextField();
	}

	private void addNewIngredientRow(Ingredient ingredient) throws IOException {
		FXMLLoader loader = new FXMLLoader(
				getClass().getResource("/fxml/recipes/IngredientRow.fxml"));
		Parent ingredientRow = loader.load();

		IconManager.applyThemeToTree(
				ingredientRow, appConfig.getTheme(), null
				);

		IngredientRowController controller = loader.getController();

		// Keep track of the row's controller
		ingredientRowControllers.add(controller);

		// Wire the callback for when row's delete button is pressed
		controller.setOnDelete(this::removeIngredientRow);

		// Set the ingredient fields to the data from passed ingredient
		controller.setIngredient(ingredient, appConfig.getPreferredIngredientUnits());

		// Add at 2nd last index so "Add Ingredient" button is last
		ObservableList<Node> children = ingredientsVBox.getChildren();
		children.add(children.size() - 1, ingredientRow);

		// Request focus in the "name" field
		controller.requestFocusInNameTextField();
	}

	private void removeIngredientRow(IngredientRowController controller) {

		int vboxElementsPlusOneIngredientMinimum = 4;
		ObservableList<Node> children = ingredientsVBox.getChildren();

		/* Every recipe should have at least one ingredient. This ensures users
		 * can't delete the only ingredient row in the screen. */
		if (children.size() > vboxElementsPlusOneIngredientMinimum) {
			userHasUnsavedChanges = true;
			ingredientRowControllers.remove(controller);
			ingredientsVBox.getChildren().remove(controller.getRoot());
		}
	}

	/**
	 * Checks that the user has entered *anything* in all the required fields.
	 * 
	 * @return boolean
	 * @since v0.1.1
	 */
	private boolean hasUserEnteredRecipeTitle() {
		String rcpTitle = recipeTitleField.getText().trim();

		if (rcpTitle != null && !rcpTitle.isEmpty()) {
			return true;
		}

		return false;
	}

	private List<String> areIngredientsValid(List<Ingredient> ingredients) {
		List<String> errors = new ArrayList<>();

		for (Ingredient ingredient : ingredients) {
			if (ingredient.getName() == null) {
				errors.add("An ingredient is missing its name.");
			}

			String name = ingredient.getName();

			try {
				String amount = ingredient.getAmount();

				if (amount == null && ingredient.getUnit() != null) {
					errors.add("Ingredient '" + name
							+ "': a unit cannot be specified without an associated amount.");
				}

			} catch (ArithmeticException e) {
				errors.add("Ingredient " + name + ": the amount is malformed or invalid.");
				logger.warn("areIngredientsValid(): Invalid amount for ingredient ", name);
			}
		}

		return errors;
	}

	private Recipe constructRecipeFromRemainingFields(List<Ingredient> ingredients) {
		Recipe newRecipe = null;
		String title = recipeTitleField.getText().trim();
		String tagsText = recipeTagsField.getText();
		String[] tags = (tagsText == null || tagsText.isBlank())
				? new String[0]
						: tagsText.split("\\s*,\\s*");
		String instructions = instructionsTextArea.getText().trim();

		newRecipe = new Recipe(title, ingredients, instructions, tags);

		return newRecipe;
	}
	
	public void setRecipeTooltips() {
		recipeTitleField.setPromptText("e.g. Massaman Curry");
		recipeTagsField.setPromptText("e.g. Sauce, Pastry, Seafood");
		instructionsTextArea.setPromptText("Add step-by-step instructions...");
	}

	@Override
	public boolean canNavigateAway() {
		return canNavigateAwayAfterConfirmingUnsavedChanges();
	}

	@Override
	public void setNavigationHandler(NavigationHandler navigationHandler) {
		this.navigationHandler = navigationHandler;		
	}

	public void setRecipeService(RecipeService recipeService) {
		this.recipeService = recipeService;
	}

	@Override
	public void setAppConfig(AppConfig appConfig) {
		this.appConfig = appConfig;
	}

	public void setCurrentSession(UserSession currentSession) {
		this.currentSession = currentSession;
	}


}
