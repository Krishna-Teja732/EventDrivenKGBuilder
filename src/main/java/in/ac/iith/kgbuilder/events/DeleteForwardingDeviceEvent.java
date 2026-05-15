package in.ac.iith.kgbuilder.events;

import org.springframework.core.retry.RetryTemplate;

import in.ac.iith.kgbuilder.database.GraphQueryHelper;
import in.ac.iith.kgbuilder.database.schema.nodes.ForwardingDevice;
import in.ac.iith.kgbuilder.utils.AsynchronousFileWriter;

public class DeleteForwardingDeviceEvent extends Event {

	private final ForwardingDevice forwardingDevice;

	public DeleteForwardingDeviceEvent(String forwardingDeivceID,
			GraphQueryHelper graphQueryHelper,
			RetryTemplate retryTemplate,
			boolean debugEnabled,
			AsynchronousFileWriter eventMetricsWriter,
			AsynchronousFileWriter eventInfoWriter) {
		super(graphQueryHelper, retryTemplate, debugEnabled, eventMetricsWriter, eventInfoWriter);
		this.forwardingDevice = new ForwardingDevice(forwardingDeivceID);
	}

	@Override
	public Void execute() {
		graphQueryHelper.deleteFowardingDevice(forwardingDevice);
		return null;
	}

	@Override
	public String computeHashID() {
		return this.forwardingDevice.nodeID();
	}
}
