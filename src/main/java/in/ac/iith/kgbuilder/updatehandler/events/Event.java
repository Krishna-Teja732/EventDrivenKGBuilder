package in.ac.iith.kgbuilder.updatehandler.events;

import org.springframework.data.repository.Repository;

public interface Event {
	public void execute(Repository repository);
}
