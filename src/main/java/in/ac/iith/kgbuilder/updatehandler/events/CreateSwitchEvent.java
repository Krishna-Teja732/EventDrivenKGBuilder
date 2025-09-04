package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

import org.springframework.beans.TypeMismatchException;
import org.springframework.data.repository.Repository;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class CreateSwitchEvent implements Event {

	private Long datapathID;

	@Override
	public void execute(Repository repository) {
		if (!(repository instanceof OpenFlowSwitchRepository)) {
			throw new TypeMismatchException(repository, OpenFlowSwitchRepository.class);
		}
		OpenFlowSwitchRepository switchRepository = (OpenFlowSwitchRepository) repository;

		if (switchRepository.existsById(datapathID)) {
			return;
		}
		switchRepository.createSwitch(datapathID);
	}
}
