package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;
import in.ac.iith.kgbuilder.api.dto.link.PortDTO;
import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public class DeleteLinkEvent extends Event {
	private final LinkDTO linkDTO;

	public DeleteLinkEvent(LinkDTO linkDTO, ForwardingDeviceRepository deviceRepository) {
		super(deviceRepository);
		this.linkDTO = linkDTO;
	}

	@Override
	public Void execute() {
		PortDTO src = linkDTO.src_port();
		PortDTO dst = linkDTO.dst_port();
		deviceRepository.deleteLink(src.forwardingDeviceID(), src.port_no(), dst.forwardingDeviceID(),
				dst.port_no());

		return null;
	}

}
