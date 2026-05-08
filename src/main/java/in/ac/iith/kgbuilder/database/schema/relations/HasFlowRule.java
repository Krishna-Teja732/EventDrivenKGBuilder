package in.ac.iith.kgbuilder.database.schema.relations;

import org.apache.commons.codec.digest.DigestUtils;
import org.neo4j.graphdb.RelationshipType;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.nodes.ForwardingDevice;

public class HasFlowRule extends HashKGRelation {

	private ForwardingDevice forwardingDevice;

	private int priority;

	private FlowRule flowRule;

	public HasFlowRule(int priority, FlowRule flowRule, ForwardingDevice forwardingDevice) {
		super(DigestUtils.sha256Hex(flowRule.nodeID() + ":" + forwardingDevice.nodeID()),
				RelationshipType.withName(HasFlowRule.class.getSimpleName()));
		this.forwardingDevice = forwardingDevice;
		this.priority = priority;
		this.flowRule = flowRule;
	}

	public FlowRule flowRule() {
		return flowRule;
	}

	public int priority() {
		return priority;
	}

	public ForwardingDevice forwardingDevice() {
		return forwardingDevice;
	}

	@Override
	public String toString() {
		return String.format("HasFlowRule[priority: %d, %s]", this.priority, this.flowRule);
	}
}
