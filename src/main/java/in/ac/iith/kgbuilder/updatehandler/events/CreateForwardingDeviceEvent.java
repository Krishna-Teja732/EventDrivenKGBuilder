package in.ac.iith.kgbuilder.updatehandler.events;

import org.springframework.core.retry.RetryTemplate;

import in.ac.iith.kgbuilder.database.repository.ForwardingDeviceRepository;
import in.ac.iith.kgbuilder.utils.AsynchronousLogger;

public class CreateForwardingDeviceEvent extends Event {

	private final String forwardingDeviceID;

	public CreateForwardingDeviceEvent(String forwardingDeviceID,
			ForwardingDeviceRepository deviceRepository,
			RetryTemplate retryTemplate,
			AsynchronousLogger metricsLogger,
			AsynchronousLogger infoLogger) {
		super(deviceRepository, retryTemplate, metricsLogger, infoLogger);
		this.forwardingDeviceID = forwardingDeviceID;
	}

	@Override
	public String computeHashID() {
		return forwardingDeviceID;
	}

	@Override
	public void doWork() {
		if (!deviceRepository.existsById(forwardingDeviceID)) {
			deviceRepository.createForwardingDevice(forwardingDeviceID);
		}
	}
}
