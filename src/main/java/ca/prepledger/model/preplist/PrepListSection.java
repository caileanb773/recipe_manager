package ca.prepledger.model.preplist;

import java.util.ArrayList;
import java.util.List;

/**
 * A representation of one Section (or 'Station') in the brigade system. A
 * section has a name and a List of PrepListTasks, which represent everything
 * that specific section has to get done during a work day. 
 * 
 * @since v0.1.3
 */
public class PrepListSection {

	private String name;
	private List<PrepListTask> tasks;
	
	
	public PrepListSection() {
		tasks = new ArrayList<>();
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public List<PrepListTask> getTasks() {
		return tasks;
	}

	public void setTasks(List<PrepListTask> tasks) {
		this.tasks = tasks;
	}
	
}
