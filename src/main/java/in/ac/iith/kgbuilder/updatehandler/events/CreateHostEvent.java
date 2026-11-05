package in.ac.iith.kgbuilder.updatehandler.events;

import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.core.retry.RetryTemplate;

import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;
import in.ac.iith.kgbuilder.utils.AsynchronousLogger;

public class CreateHostEvent extends Event {

	private final HostDTO hostDTO;

	public CreateHostEvent(HostDTO hostDTO,
			ForwardingDeviceRepository deviceRepository,
			RetryTemplate retryTemplate,
			AsynchronousLogger metricsLogger,
			AsynchronousLogger infoLogger) {
		super(deviceRepository, retryTemplate, metricsLogger, infoLogger);
		this.hostDTO = hostDTO;
	}

	@Override
	public String computeHashID() {
		return DigestUtils.sha256Hex(hostDTO.port().forwardingDeviceID() + ":" + hostDTO.mac_address());
	}

	@Override
	public void doWork() {
		deviceRepository.createHost(
				hostDTO.mac_address(),
				hostDTO.port().forwardingDeviceID(),
				hostDTO.port().port_no());
	}
}
