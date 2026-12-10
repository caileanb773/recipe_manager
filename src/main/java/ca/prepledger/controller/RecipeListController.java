package ca.prepledger.controller;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.controlsfx.control.textfield.CustomTextField;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ca.prepledger.config.AppConfig;
import ca.prepledger.config.Configurable;
import ca.prepledger.config.RecipeDisplayType;
import ca.prepledger.model.Recipe;
import ca.prepledger.navigation.ContextArea;
import ca.prepledger.navigation.Navigable;
import ca.prepledger.navigation.NavigationHandler;
import ca.prepledger.service.RecipeService;
import ca.prepledger.session.UserSession;
import ca.prepledger.util.IconManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Controller class which handles input from the view and delegates actions.
 * 
 * @author Cailean Bernard
 * @since v0.1.0
 */
public class RecipeListController implements Navigable, Configurable {

	// FXML Elements
	@FXML private Button gridViewBtn;
	@FXML private Button listViewBtn;
	@FXML private Button addRecipeBtn;
	@FXML private ScrollPane recipeScrollPane;
	@FXML private GridPane gridView;
	@FXML private VBox listView;
	@FXML private Label recipeCountLabel;
	@FXML private CustomTextField recipeSearchField;
	@FXML private Button filterResetBtn;
	@FXML private ComboBox<String> recipeSortComboBox;
	@FXML private StackPane listStackPane;
	@FXML private Label fetchingRecipesLabel;

	// Injectables
	private NavigationHandler navigationHandler;
	private RecipeService recipeService;
	private AppConfig appConfig;
	private UserSession currentSession;

	// Flags
	private boolean gridCardsInitialized = false;
	private boolean listCardsInitialized = false;

	// Misc
	private List<Recipe> cachedRecipes;
	private Map<Recipe, Node> cachedGridCards;
	private Map<Recipe, Node> cachedListCards;
	private RecipeDisplayType viewingMode;
	private int recipeCount = 0;
	private double scrollSpeedMultiplier = 3.0;
	private static final Logger logger = LoggerFactory.getLogger(RecipeListController.class);


	@FXML
	private void initialize() {
		cachedRecipes = new ArrayList<>();
		cachedGridCards = new HashMap<>();
		cachedListCards = new HashMap<>();
		
		recipeSortComboBox.getItems().addAll("Name: A-Z", "Name: Z-A");
		
		// This label is only shown for as long as it takes to grab recipes from backend
		// XXX confirm that this is actually displayed; hard to test
		fetchingRecipesLabel = new Label("Fetching Recipes...");
		listStackPane.getChildren().add(fetchingRecipesLabel);
		
		recipeScrollPane.addEventFilter(ScrollEvent.SCROLL, event -> {
            // Check if Ctrl (or Cmd on macOS via isShortcutDown()) is held
            if (event.isShortcutDown() && event.getDeltaY() != 0) {
                
                // Calculate total scrollable height
                double contentHeight = recipeScrollPane.getContent().getBoundsInLocal().getHeight();
                double viewportHeight = recipeScrollPane.getViewportBounds().getHeight();
                double scrollableHeight = contentHeight - viewportHeight;

                if (scrollableHeight > 0) {
                    // Convert pixel delta to a 0.0–1.0 vvalue shift
                    double deltaV = (event.getDeltaY() * scrollSpeedMultiplier) / scrollableHeight;
                    double newVvalue = recipeScrollPane.getVvalue() - deltaV;

                    // Clamp between 0.0 (top) and 1.0 (bottom)
                    recipeScrollPane.setVvalue(Math.max(0.0, Math.min(1.0, newVvalue)));
                }

                // Prevent the ScrollPane from also applying its default 1x scroll
                event.consume();
            }
        });
	}

	public void initializeViewingMode() {
		viewingMode = appConfig.getRecipeDisplayType();

		if (viewingMode == null) {
			logger.error("initializeViewingMode(): ViewingMode is null, defaulting to GRID.");
			viewingMode = RecipeDisplayType.GRID;
		}
		
		// Remove the "Fetching recipes" label so it doesn't interfere w/ display
		listStackPane.getChildren().remove(fetchingRecipesLabel);

		if (viewingMode == RecipeDisplayType.GRID) {
			toggleGridViewMode();
		} else {
			toggleListViewMode();
		}
	}

	@FXML
	public void onGridViewBtnClicked() {
		if (viewingMode == RecipeDisplayType.GRID) {
			return;
		}

		resetSearchFilter();
		toggleGridViewMode();
	}

	@FXML
	public void onListViewBtnClicked() {
		if (viewingMode == RecipeDisplayType.LIST) {
			return;
		}

		resetSearchFilter();
		toggleListViewMode();
	}

	private void setGridViewBtnActive() {
		gridViewBtn.getStyleClass().add("active");
	}

	private void setGridViewBtnInactive() {
		gridViewBtn.getStyleClass().remove("active");
	}

	private void setListViewBtnActive() {
		listViewBtn.getStyleClass().add("active");
	}

	private void setListViewBtnInactive() {
		listViewBtn.getStyleClass().remove("active");
	}

	private void toggleGridViewMode() {
		viewingMode = RecipeDisplayType.GRID;
		setGridViewBtnActive();
		setListViewBtnInactive();
		showGridView();
		renderCachedRecipes();
	}

	private void toggleListViewMode() {
		viewingMode = RecipeDisplayType.LIST;
		setListViewBtnActive();
		setGridViewBtnInactive();
		showListView();
		renderCachedRecipes();
	}

	@FXML
	public void onAddRecipeButtonClicked() {
		try {
			navigationHandler.navigateTo(ContextArea.ADD_RECIPE);
		} catch (IOException e) {
			logger.error("onAddRecipeButtonClicked(): IOException encountered: {}", e);
		}
	}

	private void showGridView() {
		gridView.setVisible(true);
		gridView.setManaged(true);
		listView.setVisible(false);
		listView.setManaged(false);
	}

	private void showListView() {
		listView.setVisible(true);
		listView.setManaged(true);
		gridView.setVisible(false);
		gridView.setManaged(false);
	}

	private void addRecipeGridCardToGridDisplay(Recipe recipe) {
		try {
			FXMLLoader loader = new FXMLLoader(
					getClass().getResource("/fxml/recipes/RecipeGridCard.fxml")
					);

			Node card = loader.load();

			RecipeGridCardController controller = loader.getController();
			controller.setRecipe(recipe);

			// Dependency injection for Recipe Service
			controller.setRecipeService(recipeService);
			controller.setOnRecipeDeleted(this::refreshDisplayedRecipes);
			controller.setNavigationHandler(navigationHandler);
			controller.setSession(currentSession);			
			
			IconManager.applyThemeToTree(card, appConfig.getTheme(), null);

			int index = cachedGridCards.size();

			int column = index % 3;
			int row = index / 3;

			cachedGridCards.put(recipe, card);
			gridView.add(card, column, row);

		} catch (IOException e) {
			logger.error("onRecipeCardClicked(): IOException encountered: {}", e);
		}
	}

	private void addRecipeListCardToListDisplay(Recipe recipe) {
		try {
			FXMLLoader loader = new FXMLLoader(
					getClass().getResource("/fxml/recipes/RecipeListCard.fxml")
					);

			Node card = loader.load();

			RecipeListCardController controller = loader.getController();
			controller.setRecipe(recipe);

			// Dependency injection for Recipe Service
			controller.setRecipeService(recipeService);
			controller.setOnRecipeDeleted(this::refreshDisplayedRecipes);
			controller.setNavigationHandler(navigationHandler);
			controller.setSession(currentSession);			
			
			IconManager.applyThemeToTree(card, appConfig.getTheme(), null);

			cachedListCards.put(recipe, card);
			listView.getChildren().add(card);

		} catch (IOException e) {
			logger.error("onRecipeCardClicked(): IOException encountered: {}", e);
		}
	}

	public void refreshDisplayedRecipes() {		
		// XXX fetch latest recipe data (dependent on online status)
		try {
			cachedRecipes = recipeService.getAllRecipes(currentSession);
		} catch (IOException | InterruptedException e) {
			logger.error("refreshDisplayedRecipes(): Failed to get recipes from service.", e);
		}
		
		if (cachedRecipes == null) {
			logger.warn("refreshDisplayedRecipes(): cachedRecipes == null.");
			return;
		}
		
		// invalidate the card caches and reset flags
		cachedListCards.clear();
		cachedGridCards.clear();
		gridCardsInitialized = false;
		listCardsInitialized = false;

		// clear existing nodes from list and grid containers
		removeAllDisplayedRecipes();

		// re-render recipe cards from cached list of recipes
		renderCachedRecipes();
	}

	private void renderCachedRecipes() {
		if (cachedRecipes != null) {
			recipeCount = cachedRecipes.size();

			if (viewingMode == RecipeDisplayType.GRID) {
				if (!gridCardsInitialized) {
					for (Recipe recipe : cachedRecipes) {
						addRecipeGridCardToGridDisplay(recipe);												
					}

					gridCardsInitialized = true;
				}				
			} else {
				if (!listCardsInitialized) {
					for (Recipe recipe : cachedRecipes) {			
						addRecipeListCardToListDisplay(recipe);							
					}		

					listCardsInitialized = true;					
				}
			}

			recipeCountLabel.setText(recipeCount + " recipes");
		} else {
			logger.info("refreshDisplayedRecipes(): Recipe list is null.");
		}
	}

	private void removeAllDisplayedRecipes() {
		recipeCount = 0;
		gridView.getChildren().clear();
		listView.getChildren().clear();
	}

	public void initializeSearchField() {
		
		// Construct the reset button that lives in the text field
		URL resetIcon = getClass().getResource(
				"/img/icon/scaled/light/reset.png");
		
		ImageView resetBtnImg = new ImageView(
				new Image(resetIcon.toExternalForm()));
		
		filterResetBtn = new Button("", resetBtnImg);
		filterResetBtn.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
		filterResetBtn.getStyleClass().add("icon-only-button");
		filterResetBtn.setOnAction(e -> {
			onFilterResetBtnClicked();
		});
		
		recipeSearchField.setRight(filterResetBtn);
		recipeSearchField.textProperty().addListener(
				(observable, pref, last) -> filterRecipes(recipeSearchField.getText())
				);
	}
	
	private void filterRecipes(String text) {
		String query = text.toLowerCase().trim();
		
		for (Recipe recipe : cachedRecipes) {
			boolean matches = recipe.getTitle().toLowerCase().contains(query)
					|| recipe.getTags().stream().anyMatch(
							tag -> tag.toLowerCase().contains(query)
							);
			
			Node gridCard = cachedGridCards.get(recipe);
			Node listCard = cachedListCards.get(recipe);
			
			if (gridCard != null) {
				gridCard.setVisible(matches);
				gridCard.setManaged(matches);
			}
			
			if (listCard != null) {
				listCard.setVisible(matches);
				listCard.setManaged(matches);
			}			
		}
		
		rearrangeGridCards();
	}
	
	private void rearrangeGridCards() {
		gridView.getChildren().clear();
		
		int index = 0;
		
		for (Recipe recipe : cachedRecipes) {
			Node card = cachedGridCards.get(recipe);
			
			if (card != null && card.isVisible()) {
				GridPane.setColumnIndex(card, index % 3);
				GridPane.setRowIndex(card, index / 3);
				gridView.getChildren().add(card);
				index++;
			}
		}
	}
	
	private void rearrangeListCards() {
		listView.getChildren().clear();
		
		for (Recipe recipe : cachedRecipes) {
			Node card = cachedListCards.get(recipe);
			
			if (card != null) {
				listView.getChildren().add(card);
			}
		}
	}
	
	@FXML
	private void onFilterResetBtnClicked() {
		resetSearchFilter();
	}
	
	public void resetSearchFilter() {
		recipeSearchField.clear();
		filterRecipes("");
	}
	
	@FXML
	private void onRecipeSortComboBoxChanged() {
		String sortOption = recipeSortComboBox.getValue();
		
		if (sortOption == null) {
			return;
		}
		
		Comparator<Recipe> comparator =
				Comparator.comparing(Recipe::getTitle, String.CASE_INSENSITIVE_ORDER);
		
		if (sortOption.equals("Name: Z-A")) {
			comparator = comparator.reversed();
		}
		
		cachedRecipes.sort(comparator);
		
		filterRecipes(recipeSearchField.getText());
		rearrangeGridCards();
		rearrangeListCards();
	}
	
	public void setRecipeService(RecipeService recipeService) {
		this.recipeService = recipeService;
	}

	public void setNavigationHandler(NavigationHandler navigationHandler) {
		this.navigationHandler = navigationHandler;
	}

	@Override
	public void setAppConfig(AppConfig appConfig) {
		this.appConfig = appConfig;
	}
	
	public void setSession(UserSession currentSession) {
		this.currentSession = currentSession;
	}

}
