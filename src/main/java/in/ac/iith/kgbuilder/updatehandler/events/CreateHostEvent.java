package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.database.GraphQueryHelper;
import in.ac.iith.kgbuilder.database.schema.nodes.ForwardingDevice;
import in.ac.iith.kgbuilder.database.schema.nodes.Host;
import in.ac.iith.kgbuilder.database.schema.relations.ConnectedTo;

public class CreateHostEvent extends Event {

	private final HostDTO hostDTO;

	public CreateHostEvent(HostDTO hostDTO, GraphQueryHelper graphQueryHelper) {
		super(graphQueryHelper);
		this.hostDTO = hostDTO;
	}

	@Override
	public void run() {
		var forwardingDevice = new ForwardingDevice(hostDTO.port().forwardingDeviceID());
		var host = new Host(hostDTO.mac_address(), hostDTO.port().port_no());
		var hostLink = new ConnectedTo(host, -1L, forwardingDevice, host.forwardingDevicePort());
		var fdLink = new ConnectedTo(forwardingDevice, host.forwardingDevicePort(), host, -1L);
		graphQueryHelper.createGraphNode(host);
		graphQueryHelper.createHostLink(hostLink, fdLink);
	}
}
