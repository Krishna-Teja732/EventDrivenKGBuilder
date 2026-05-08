package in.ac.iith.kgbuilder.database.schema.relations;

import org.apache.commons.codec.digest.DigestUtils;
import org.neo4j.graphdb.RelationshipType;

import in.ac.iith.kgbuilder.database.schema.nodes.*;

public class ConnectedTo extends HashKGRelation {

	private final HashKGNode src;

	private final HashKGNode dst;

	private final long src_port;

	private final long dst_port;

	public ConnectedTo(HashKGNode srcDevice, Long src_port, HashKGNode dstDevice, Long dst_port) {
		super(DigestUtils.sha256Hex(srcDevice.nodeID() + ":" + src_port + dstDevice.nodeID() + dst_port),
				RelationshipType.withName(ConnectedTo.class.getSimpleName()));
		this.src = srcDevice;
		this.src_port = src_port;
		this.dst = dstDevice;
		this.dst_port = dst_port;
	}

	public HashKGNode srcDevice() {
		return src;
	}

	public HashKGNode dstDevice() {
		return dst;
	}

	public long src_port() {
		return src_port;

	}

	public long dst_port() {
		return dst_port;
	}

	@Override
	public String toString() {
		return String.format("ConnectedTo[src: %s, dst: %s]", src.nodeID(), dst.nodeID());
	}

}
