package in.ac.iith.kgbuilder.database.schema.relations;

import org.apache.commons.codec.digest.DigestUtils;
import org.neo4j.graphdb.RelationshipType;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.schema.nodes.ForwardingDevice;

public class HasFlowRule extends HashKGRelation {

	private HasFlowRule() {
	}

	public static String buildRelationID(String flowRuleID, String forwardingDeviceID) {
		return DigestUtils.sha256Hex(flowRuleID + ":" + forwardingDeviceID);
	}

}
