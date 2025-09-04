package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

import lombok.AllArgsConstructor;
import org.springframework.beans.TypeMismatchException;
import org.springframework.data.repository.Repository;

@AllArgsConstructor
public class CreateHostEvent implements Event {

	private HostDTO hostDTO;

	@Override
	public void execute(Repository repository) {
		if (!(repository instanceof OpenFlowSwitchRepository)) {
			throw new TypeMismatchException(repository, OpenFlowSwitchRepository.class);
		}
		OpenFlowSwitchRepository switchRepository = (OpenFlowSwitchRepository) repository;

		switchRepository.createHost(
				hostDTO.mac_address(),
				hostDTO.port().datapathID(),
				hostDTO.port().port_no());
	}
}
