package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.HashSet;

import org.apache.commons.codec.digest.DigestUtils;
import org.neo4j.graphdb.Label;

public class FlowMatch extends HashKGNode {

	private HashSet<MatchType> matchTypes;

	public FlowMatch(HashSet<MatchType> matchTypes) {
		super(buildNodeID(matchTypes), Label.label(FlowMatch.class.getSimpleName()));
		this.matchTypes = matchTypes;
	}

	private static String buildNodeID(HashSet<MatchType> matchTypes) {
		StringBuilder builder = new StringBuilder();

		for (MatchType matchType : matchTypes) {
			builder.append(matchType.nodeID() + ":");
		}

		return DigestUtils.sha256Hex(builder.toString());
	}

	public HashSet<MatchType> getMatchTypes() {
		return matchTypes;
	}

	@Override
	public String toString() {
		return String.format("FlowMatch[%s]", this.matchTypes.toString());
	}
}
