package in.ac.iith.kgbuilder.updatehandler.events;

import java.util.List;

import org.springframework.data.util.Pair;

import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;
import in.ac.iith.kgbuilder.api.dto.link.PortDTO;

import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;

public class CreateLinkEvent extends Event {

	private LinkDTO linkDTO;

	public CreateLinkEvent(Long datapathID, LinkDTO linkDTO, ForwardingDeviceRepository deviceRepository) {
		super(datapathID, deviceRepository);
		this.linkDTO = linkDTO;
	}

	@Override
	public List<Pair<String, String>> execute() {
		PortDTO src = linkDTO.src_port();
		PortDTO dst = linkDTO.dst_port();
		deviceRepository.createLink(src.datapathID(), src.port_no(), dst.datapathID(), dst.port_no());
		return List.of();
	}

}
