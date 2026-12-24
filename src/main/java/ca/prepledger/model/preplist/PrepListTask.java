package ca.prepledger.model.preplist;

/**
 * Representation of one task in a prep list. A PrepListSection has a List of
 * PrepListTask, which have names and a completion status.
 * 
 * @since v0.1.3
 */
public class PrepListTask {
	
	private String name;
	private boolean isCompleted;
	
	
	public PrepListTask() {
		isCompleted = false;
	}
	
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public boolean isCompleted() {
		return isCompleted;
	}
	public void setCompleted(boolean isCompleted) {
		this.isCompleted = isCompleted;
	}


}
