package in.ac.iith.kgbuilder.events;

import org.springframework.core.retry.RetryTemplate;

import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;
import in.ac.iith.kgbuilder.api.dto.link.PortDTO;
import in.ac.iith.kgbuilder.database.GraphQueryHelper;
import in.ac.iith.kgbuilder.database.schema.nodes.ForwardingDevice;
import in.ac.iith.kgbuilder.database.schema.relations.ConnectedTo;
import in.ac.iith.kgbuilder.utils.AsynchronousFileWriter;

public class CreateLinkEvent extends Event {

	private LinkDTO linkDTO;

	private ConnectedTo link;

	public CreateLinkEvent(LinkDTO linkDTO,
			GraphQueryHelper graphQueryHelper,
			RetryTemplate retryTemplate,
			boolean debugEnabled,
			AsynchronousFileWriter eventMetricsWriter,
			AsynchronousFileWriter eventInfoWriter) {
		super(graphQueryHelper, retryTemplate, debugEnabled, eventMetricsWriter, eventInfoWriter);
		this.linkDTO = linkDTO;
	}

	@Override
	public Void execute() {
		PortDTO src = linkDTO.src_port();
		PortDTO dst = linkDTO.dst_port();
		graphQueryHelper.createLink(link);
		return null;
	}

	@Override
	public String computeHashID() {
		if (link == null) {
			PortDTO src = linkDTO.src_port();
			PortDTO dst = linkDTO.dst_port();
			link = new ConnectedTo(new ForwardingDevice(src.forwardingDeviceID()),
					src.port_no(),
					new ForwardingDevice(dst.forwardingDeviceID()),
					dst.port_no());
		}
		return link.relationID();
	}

}
