package in.ac.iith.kgbuilder.updatehandler.events;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowRule;
import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;

import lombok.experimental.SuperBuilder;
import org.springframework.beans.TypeMismatchException;
import org.springframework.data.repository.Repository;

@SuperBuilder
public class DeleteFlowRuleEvent extends FlowRuleEvent {

	@Override
	public void execute(Repository repository) {
		if (!(repository instanceof OpenFlowSwitchRepository)) {
			throw new TypeMismatchException(repository, OpenFlowSwitchRepository.class);
		}
		OpenFlowSwitchRepository switchRepository = (OpenFlowSwitchRepository) repository;

		FlowRule flowRule = this.mapDTOtoFlowRule();
		FlowMatch flowMatch = flowRule.getFlowMatch();
		switchRepository.deleteFlowRuleFromSwitch(datapathID,
				priority,
				tableID,
				flowMatch.getNodeID());
	}

}
