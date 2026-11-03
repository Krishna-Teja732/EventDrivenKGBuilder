package in.ac.iith.kgbuilder.updatehandler.events;

import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.core.retry.RetryTemplate;

import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;
import in.ac.iith.kgbuilder.api.dto.link.PortDTO;

import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;
import in.ac.iith.kgbuilder.utils.AsynchronousLogger;

public class CreateLinkEvent extends Event {

	private final LinkDTO linkDTO;

	public CreateLinkEvent(LinkDTO linkDTO,
			ForwardingDeviceRepository deviceRepository,
			RetryTemplate retryTemplate,
			AsynchronousLogger metricsLogger,
			AsynchronousLogger infoLogger) {
		super(deviceRepository, retryTemplate, metricsLogger, infoLogger);
		this.linkDTO = linkDTO;
	}

	@Override
	public String computeHashID() {
		return DigestUtils.sha256Hex(linkDTO.src_port().port_no() + ":"
				+ linkDTO.src_port().forwardingDeviceID() + ":"
				+ linkDTO.dst_port().port_no() + ":"
				+ linkDTO.dst_port().forwardingDeviceID());
	}

	@Override
	public void doWork() {
		PortDTO src = linkDTO.src_port();
		PortDTO dst = linkDTO.dst_port();
		deviceRepository.createLink(src.forwardingDeviceID(), src.port_no(), dst.forwardingDeviceID(),
				dst.port_no());
	}

}
