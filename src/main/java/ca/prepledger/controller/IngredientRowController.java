package ca.prepledger.controller;

import java.math.BigDecimal;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ca.prepledger.model.Fraction;
import ca.prepledger.model.Ingredient;
import ca.prepledger.model.IngredientUnit;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;

/**
 * Controller class which handles input from the view and delegates actions.
 * 
 * @author Cailean Bernard
 * @since v0.1.0
 */
public class IngredientRowController {

	@FXML private GridPane rootNode;
	@FXML private Button deleteIngredientButton;
	@FXML private TextField ingredientNameField;
	@FXML private ComboBox<String> ingredientUnitComboBox;
	@FXML private TextField ingredientAmountField;
	@FXML private TextField ingredientNotesField;

	private Consumer<IngredientRowController> onDelete;
	private Runnable onIngredientChanged;
	private boolean initializing = true;
	private boolean changeTrackingEnabled = false;
	private static final Logger logger = LoggerFactory.getLogger(IngredientRowController.class);


	@FXML
	private void initialize() {
		setUnitComboBoxItems();
		initializeHandleDownArrowKeyPress();

		ingredientNameField.textProperty().addListener(
				(obs, oldValue, newValue) -> {
					if (!initializing) {
						notifyIngredientChanged();						
					}
				}
				);

		ingredientAmountField.textProperty().addListener(
				(obs, oldValue, newValue) -> {
					if (!initializing) {
						notifyIngredientChanged();
					}
				}
				);

		ingredientUnitComboBox.valueProperty().addListener(
				(obs, oldValue, newValue) -> {
					if (!initializing) {
						notifyIngredientChanged();
					}
				}
				);

		ingredientNotesField.textProperty().addListener(
				(obs, oldValue, newValue) -> {
					if (!initializing) {
						notifyIngredientChanged();
					}
				}
				);

		initializing = false;
	}

	public void setUnitComboBoxItems() {	
		ObservableList<String> items = ingredientUnitComboBox.getItems();
		items.add("g");
		items.add("kg");
		items.add("mg");
		items.add("oz");
		items.add("lbs");
		items.add("cup");
		items.add("ml");
		items.add("liter");
		items.add("fl. oz");
		items.add("%");
	}

	public void initializeHandleDownArrowKeyPress() {
		ingredientUnitComboBox.getEditor().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
			if (event.getCode() == KeyCode.DOWN && !ingredientUnitComboBox.isShowing()) {
				ingredientUnitComboBox.show();
				event.consume();
			}
		});

	}

	@FXML
	public void onDeleteIngredientButtonClicked() {
		if (onDelete != null) {
			onDelete.accept(this);
		} else {
			logger.error("onDeleteIngredientButtonClicked(): onDelete consumer is null.");
		}
	}

	public void requestFocusInNameTextField() {
		ingredientNameField.requestFocus(); 
	}

	// Getters & Setters

	public GridPane getRoot() {
		return rootNode;
	}

	public void setOnDelete(Consumer<IngredientRowController> onDelete) {
		this.onDelete = onDelete;
	}

	public void setDefaultPromptText() {
		ingredientNameField.setPromptText("e.g. Smoked Paprika");
		ingredientUnitComboBox.setPromptText("Select Unit");
		ingredientAmountField.setPromptText("e.g. 50");
		ingredientNotesField.setPromptText("e.g. crushed");
	}

	public Ingredient getIngredient() {
		Fraction frac = getIngredientAmount();
		String unit = getIngredientUnit();
		String name = getIngredientName();
		String notes = getIngredientNotes();

		return new Ingredient(frac, unit, name, notes);
	}

	public String getIngredientName() {
		String val = ingredientNameField.getText();

		if (val == null || val.trim().isEmpty()) {
			return null;
		}		

		return val;
	}

	public Fraction getIngredientAmount() {
		String amountStr = ingredientAmountField.getText();

		if (amountStr == null || amountStr.trim().isEmpty()) {
			return null;
		}

		if (Fraction.isFraction(amountStr)) {
			return Fraction.parseFraction(amountStr);
		}

		return new Fraction(new BigDecimal(amountStr));
	}

	public String getIngredientUnit() {
		String val = ingredientUnitComboBox.getValue();

		if (val == null || val.trim().isEmpty()) {
			return null;
		}

		return val;
	}

	public String getIngredientNotes() {
		String val = ingredientNotesField.getText(); 

		if (val == null || val.trim().isEmpty()) {
			return null;
		}

		return val;
	}

	public void setIngredient(Ingredient ingredient, IngredientUnit unitType) {
		String name = ingredient.getName();
		String unit = ingredient.getUnit();
		String amt;
		
		// Ingredients can either be displayed in fractional or decimal form
		if (unitType == IngredientUnit.DECIMAL) {
			amt = ingredient.getAmountDecimal().toPlainString();	
		} else {
			amt = ingredient.getAmountFraction().toString();
		}
		
		String note = ingredient.getNotes();
		ingredientNameField.setText((name == null) ? null : name);
		ingredientUnitComboBox.setValue((unit == null) ? null : unit);
		ingredientAmountField.setText((amt == null) ? null : amt);
		ingredientNotesField.setText((note == null) ? null : note);
	}

	public void enableChangeTracking() {
		changeTrackingEnabled = true;
	}

	private void notifyIngredientChanged() {
		if (changeTrackingEnabled && onIngredientChanged != null) {
			onIngredientChanged.run();
		}
	}

	public void setIngredientName(String name) {
		ingredientNameField.setText(name);
	}

	public void setIngredientAmount(Fraction amount) {
		ingredientAmountField.setText(amount.toString());
	}

	public void setIngredientUnit(String unit) {
		ingredientUnitComboBox.setValue(unit);
	}

	public void setIngredientNotes(String notes) {
		ingredientNotesField.setText(notes);
	}

	public void setOnIngredientChanged(Runnable callback) {
		this.onIngredientChanged = callback;
	}

}
