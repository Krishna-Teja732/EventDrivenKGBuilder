package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;
import in.ac.iith.kgbuilder.api.dto.link.PortDTO;
import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

public class DeleteLinkEvent extends Event {
	private LinkDTO linkDTO;

	public DeleteLinkEvent(Long datapathID, LinkDTO linkDTO) {
		super(datapathID);
		this.linkDTO = linkDTO;
	}

	@Override
	public void run(OpenFlowSwitchRepository switchRepository) {
		PortDTO src = linkDTO.src_port();
		PortDTO dst = linkDTO.dst_port();

		switchRepository.deleteLink(src.datapathID(), src.port_no(), dst.datapathID(), dst.port_no());
	}
}
