package ca.prepledger.controller;

import java.math.BigDecimal;

import ca.prepledger.model.Fraction;
import ca.prepledger.model.Ingredient;
import ca.prepledger.model.IngredientUnit;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Controller class which handles input from the view and delegates actions.
 * 
 * @author Cailean Bernard
 * @since v0.1.0
 */
public class CollapsibleIngredientRowController {
		
	@FXML private Label ingredientName;	
	@FXML private Label ingredientAmtUnit;	
	@FXML private Label ingredientNotes;

	private Ingredient ingredient;
	
	
	public void setIngredient(Ingredient ing) {
		this.ingredient = ing;
	}
	
	public void initializeIngredientFields(IngredientUnit unitType) {
		String name = ingredient.getName();
		String amount;
		
		// Ingredient units can be displayed in either fractional or decimal
		if (unitType == IngredientUnit.DECIMAL) {
			amount = ingredient.getAmountDecimal().toPlainString();			
		} else {
			amount = ingredient.getAmountFraction().toString();
		}
		
		String unit = ingredient.getUnit();
		String notes = ingredient.getNotes();
		
		if (name != null) {
			ingredientName.setText(name);
		}

		if (amount != null) {			
			if (unit != null) {
				ingredientAmtUnit.setText(amount + " " + unit);
			} else {
				ingredientAmtUnit.setText(amount);
			}
		}

		if (notes != null) {
			ingredientNotes.setText(notes);
		}
	}
		
	public Ingredient getIngredient() {
		return this.ingredient;
	}
	
	public void setScale(BigDecimal scale, IngredientUnit unit) {
	    Fraction originalAmount = ingredient.getAmountFraction();
	    String displayedAmount;

	    if (originalAmount == null) {
	        return;
	    }

	    // Scale the amount in BigDecimal form
	    BigDecimal scaledAmount = Fraction.toBigDecimal(
	    		originalAmount).multiply(scale).stripTrailingZeros();
    
	    // Convert the amount to the preferred display type	    
	    if (unit == IngredientUnit.DECIMAL) {
	    	displayedAmount = scaledAmount.toPlainString();
	    } else {
	    	displayedAmount = new Fraction(scaledAmount).toString();
	    }
	    
	    setScaledUnitAmountLabel(displayedAmount);
	}
	
	// For scaling use only
	private void setScaledUnitAmountLabel(String amount) {
		String unit = ingredient.getUnit();
		
		if (amount != null) {
			if (unit != null) {
				ingredientAmtUnit.setText(amount + " " + unit);
			} else {
				ingredientAmtUnit.setText(amount);
			}
		}
	}
	
}
