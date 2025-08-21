package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;
import in.ac.iith.kgbuilder.api.dto.link.PortDTO;
import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public class DeleteLinkEvent implements Event {
	private LinkDTO linkDTO;
	private OpenFlowSwitchRepository switchOperations;

	@Override
	public void execute() {
		PortDTO src = linkDTO.src_port();
		PortDTO dst = linkDTO.dst_port();

		this.switchOperations.deleteLink(src.datapathID(), src.port_no(), dst.datapathID(), dst.port_no());
	}
}
