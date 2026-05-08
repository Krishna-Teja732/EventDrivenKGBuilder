package in.ac.iith.kgbuilder.database.schema.nodes;

import org.apache.commons.codec.digest.DigestUtils;
import org.neo4j.graphdb.Label;

public class FlowRule extends HashKGNode {

	private final FlowMatch flowMatch;

	private final FlowAction flowAction;

	public FlowRule(FlowMatch flowMatch, FlowAction flowAction) {
		super(DigestUtils.sha256Hex(flowMatch.nodeID() + ":" + flowAction.nodeID()),
				Label.label(FlowRule.class.getSimpleName()));
		this.flowMatch = flowMatch;
		this.flowAction = flowAction;
	}

	public FlowMatch flowMatch() {
		return this.flowMatch;
	}

	public FlowAction flowAction() {
		return this.flowAction;
	}

	@Override
	public String toString() {
		return String.format("FlowRule[nodeID: %s, %s, %s]", this.nodeID, flowMatch, flowAction);
	}
}
