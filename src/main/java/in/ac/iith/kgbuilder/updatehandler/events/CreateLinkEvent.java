package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;
import in.ac.iith.kgbuilder.api.dto.link.PortDTO;
import in.ac.iith.kgbuilder.database.GraphQueryHelper;
import in.ac.iith.kgbuilder.database.schema.nodes.ForwardingDevice;
import in.ac.iith.kgbuilder.database.schema.relations.ConnectedTo;

public class CreateLinkEvent extends Event {

	private LinkDTO linkDTO;

	public CreateLinkEvent(LinkDTO linkDTO, GraphQueryHelper graphQueryHelper) {
		super(graphQueryHelper);
		this.linkDTO = linkDTO;
	}

	@Override
	public void run() {
		PortDTO src = linkDTO.src_port();
		PortDTO dst = linkDTO.dst_port();
		graphQueryHelper.createLink(new ConnectedTo(new ForwardingDevice(src.forwardingDeviceID()),
				src.port_no(), new ForwardingDevice(dst.forwardingDeviceID()), dst.port_no()));
	}

}
