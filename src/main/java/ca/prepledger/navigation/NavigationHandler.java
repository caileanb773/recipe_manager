package ca.prepledger.navigation;

import java.io.IOException;

import ca.prepledger.model.Recipe;

/**
 * Handles all context area changes; context area is defined as one of any 
 * selectable menu button from the sidebar. 
 * 
 * Certain classes might be interested that the user is attempting to navigate 
 * away from the current page; for instance, when the user is in the middle of 
 * creating a recipe and attempts to navigate away, the ContextChangeListener 
 * method will fire and alert the user that they have unsaved changes, 
 * preventing loss of work.
 * 
 * @author Cailean Bernard
 * @since v0.1.0
 */
public interface NavigationHandler {

	void navigateTo(ContextArea contextArea) throws IOException;
	void navigateTo(ContextArea contextArea, Recipe recipe) throws IOException;
	
}
