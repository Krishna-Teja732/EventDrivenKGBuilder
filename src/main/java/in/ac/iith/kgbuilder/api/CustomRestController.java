package in.ac.iith.kgbuilder.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;

import in.ac.iith.kgbuilder.database.repository.OpenFlowSwitchRepository;
import in.ac.iith.kgbuilder.updatehandler.events.*;
import in.ac.iith.kgbuilder.api.dto.flowrule.FlowRuleDTO;
import in.ac.iith.kgbuilder.api.dto.link.HostDTO;
import in.ac.iith.kgbuilder.api.dto.link.LinkDTO;

@RestController
@RequestMapping("/ryu/openflow13")
public class CustomRestController {

	@Value("${events.queue.capacity}")
	private int queueCapacity;

	@Value("${events.queue.isFair}")
	private boolean queueIsFair;

	@Autowired
	private OpenFlowSwitchRepository switchOperations;

	private Logger logger = LoggerFactory.getLogger(this.getClass());

	private ConcurrentHashMap<Long, ArrayBlockingQueue> eventQueues = new ConcurrentHashMap<>();

	@PostMapping("/{datapathID}")
	private ResponseEntity createSwitch(@PathVariable Long datapathID) {
		Event event = new CreateSwitchEvent(datapathID, switchOperations);
		ArrayBlockingQueue<Event> queue = eventQueues.getOrDefault(datapathID,
				new ArrayBlockingQueue<>(queueCapacity, queueIsFair));
		this.eventQueues.putIfAbsent(datapathID, queue);
		return pushEventToQueue(queue, event);
	}

	@DeleteMapping("/{datapathID}")
	private ResponseEntity deleteSwitch(@PathVariable Long datapathID) {
		Event event = new DeleteSwitchEvent(datapathID, switchOperations);
		ArrayBlockingQueue<Event> queue = eventQueues.get(datapathID);
		return pushEventToQueue(queue, event);
	}

	@PostMapping("/{datapathID}/{tableID}/flowrule")
	private ResponseEntity createFlowRule(
			@PathVariable Long datapathID,
			@PathVariable Long tableID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		Event event = CreateFlowRuleEvent.builder()
				.datapathID(datapathID)
				.tableID(tableID)
				.priority(flowRuleDTO.priority())
				.flowRuleDTO(flowRuleDTO)
				.switchOperations(switchOperations).build();
		ArrayBlockingQueue<Event> queue = eventQueues.get(datapathID);
		return pushEventToQueue(queue, event);
	}

	@DeleteMapping("/{datapathID}/{tableID}/flowrule")
	private ResponseEntity deleteFlowRule(
			@PathVariable Long datapathID,
			@PathVariable Long tableID,
			@RequestBody FlowRuleDTO flowRuleDTO) {
		Event event = DeleteFlowRuleEvent.builder()
				.datapathID(datapathID)
				.tableID(tableID)
				.priority(flowRuleDTO.priority())
				.flowRuleDTO(flowRuleDTO)
				.switchOperations(switchOperations)
				.build();
		ArrayBlockingQueue<Event> queue = eventQueues.get(datapathID);
		return pushEventToQueue(queue, event);
	}

	@PostMapping("/links")
	private ResponseEntity createLink(@RequestBody LinkDTO linkDTO) {
		Event event = new CreateLinkEvent(linkDTO, switchOperations);
		ArrayBlockingQueue<Event> queue = eventQueues.get(linkDTO.src_port().datapathID());
		return pushEventToQueue(queue, event);
	}

	@DeleteMapping("/links")
	private ResponseEntity deleteLink(@RequestBody LinkDTO linkDTO) {
		Event event = new DeleteLinkEvent(linkDTO, switchOperations);
		ArrayBlockingQueue<Event> queue = eventQueues.get(linkDTO.src_port().datapathID());
		return pushEventToQueue(queue, event);
	}

	@PostMapping("/hosts")
	private ResponseEntity createHost(@RequestBody HostDTO hostDTO) {
		Event event = new CreateHostEvent(hostDTO, switchOperations);
		ArrayBlockingQueue<Event> queue = eventQueues.get(hostDTO.port().datapathID());
		return pushEventToQueue(queue, event);
	}

	private ResponseEntity pushEventToQueue(ArrayBlockingQueue<Event> queue, Event event) {
		try {
			queue.put(event);
		} catch (InterruptedException exception) {
			this.logger.error("Adding {} to queue interrupted",
					event.getClass().getSimpleName(),
					exception);
			return ResponseEntity.internalServerError().build();
		} catch (NullPointerException exception) {
			this.logger.warn("Event queue does not exist", exception);
			return ResponseEntity.badRequest().build();
		}
		return ResponseEntity.ok().build();
	}
}
