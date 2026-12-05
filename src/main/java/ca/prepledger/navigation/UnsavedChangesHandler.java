package ca.prepledger.navigation;

/**
 * Interface used to prevent navigation away from a context area if that context 
 * area has unsaved changes (Settings, New Recipe, etc.)
 * 
 * @author Cailean Bernard
 * @since v0.1.3
 */
public interface UnsavedChangesHandler {
	
	boolean canNavigateAway();

}
