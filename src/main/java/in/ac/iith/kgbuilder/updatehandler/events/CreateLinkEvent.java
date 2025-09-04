package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;
import in.ac.iith.kgbuilder.api.dto.link.PortDTO;
import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

import org.springframework.beans.TypeMismatchException;
import org.springframework.data.repository.Repository;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class CreateLinkEvent implements Event {

	private LinkDTO linkDTO;

	@Override
	public void execute(Repository repository) {
		if (!(repository instanceof OpenFlowSwitchRepository)) {
			throw new TypeMismatchException(repository, OpenFlowSwitchRepository.class);
		}
		OpenFlowSwitchRepository switchRepository = (OpenFlowSwitchRepository) repository;

		PortDTO src = linkDTO.src_port();
		PortDTO dst = linkDTO.dst_port();

		switchRepository.createLink(src.datapathID(), src.port_no(), dst.datapathID(), dst.port_no());
	}
}
