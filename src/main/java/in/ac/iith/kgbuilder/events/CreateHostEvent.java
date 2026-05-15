package in.ac.iith.kgbuilder.events;

import org.springframework.core.retry.RetryTemplate;

import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.database.GraphQueryHelper;
import in.ac.iith.kgbuilder.database.schema.nodes.ForwardingDevice;
import in.ac.iith.kgbuilder.database.schema.nodes.Host;
import in.ac.iith.kgbuilder.database.schema.relations.ConnectedTo;
import in.ac.iith.kgbuilder.utils.AsynchronousFileWriter;

public class CreateHostEvent extends Event {

	private final HostDTO hostDTO;

	public CreateHostEvent(HostDTO hostDTO,
			GraphQueryHelper graphQueryHelper,
			RetryTemplate retryTemplate,
			boolean debugEnabled,
			AsynchronousFileWriter eventMetricsWriter,
			AsynchronousFileWriter eventInfoWriter) {
		super(graphQueryHelper, retryTemplate, debugEnabled, eventMetricsWriter, eventInfoWriter);
		this.hostDTO = hostDTO;
	}

	@Override
	public Void execute() {
		var forwardingDevice = new ForwardingDevice(hostDTO.port().forwardingDeviceID());
		var host = new Host(hostDTO.mac_address(), hostDTO.port().port_no());
		var hostLink = new ConnectedTo(host, -1L, forwardingDevice, host.forwardingDevicePort());
		var fdLink = new ConnectedTo(forwardingDevice, host.forwardingDevicePort(), host, -1L);
		graphQueryHelper.createHostLink(hostLink, fdLink);
		return null;
	}

	@Override
	public String computeHashID() {
		return hostDTO.mac_address();
	}
}
