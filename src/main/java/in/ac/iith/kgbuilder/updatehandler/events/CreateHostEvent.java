package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public class CreateHostEvent implements Event {

	private HostDTO hostDTO;

	private OpenFlowSwitchRepository switchOperations;

	@Override
	public void execute() {
		this.switchOperations.createHost(
				hostDTO.mac_address(),
				hostDTO.port().datapathID(),
				hostDTO.port().port_no());
	}
}
