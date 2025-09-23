### Event Driven KG update 
- Application that builds a KG for a network 

### Prerequsite
- gradle 

### How to run
- Make sure the SDN controller and mininet is running. Refer: [Ryu-mininet](https://github.com/Krishna-Teja732/ryu-mininet)
- The application uses Neo4j database. Make sure a database is up and running. The neo4j database config is present in the application.properties file 
- Run application 
```sh
export JAVA_TOOL_OPTIONS="-Dotel.java.global-autoconfigure.enabled=true"
./gradlew clean bootJar && java -jar ./build/libs/kgbuilder-0.0.1-SNAPSHOT.jar
```

### Check Graph in neo4j
- The graph database can be viewed through neo4j: http://localhost:7474/browser/ 


### TODO
- [x] Create/Delete switch nodes 
- [x] Create and add flow entry nodes to switch 
- [x] Create and add match nodes to flow entry 
- [x] Create and add action nodes to flow entry 
- [x] Create and add match lables to match node
- [x] Create and add action lables to action node
- [x] Delete flow entry relation from switch 
- [x] Save only individual nodes neo4jOperations.save() might traverse the entire reachable graph: Use custom queries to create nodes
- [x] Check if flow rule exists before creating the nodes
- [x] Fetch only the switch and flow table node. Currently fetching a switch, fetches all the reachable nodes
- [x] Add custom relationID/or create constraints to remove duplicate relations: This could be a version issue ([ref](https://github.com/spring-projects/spring-data-neo4j/issues/2779)) (Related: hasFlowAction will be duplicate if the flow rule exists and is added to switch)
- [x] Topology update: Add switch to switch links
- [x] Topology update: Add host to switch links
- [x] Create queues to add events (Might require a custom priority queue impl)
- [x] Poll events from queue and process them 
- [x] Fix: Delete Flow Rule relation fails due to dead lock [ref](https://neo4j.com/developer/kb/explanation-of-error-deadlockdetectedexception-forseticlient-0-cant-acquire-exclusivelock/)
- [x] Fix: EventScheduler does not use the value scheduler.isFair in application.properties. The @Value field is injected postconstruction of obj 
- [x] Fix: EventScheduler.scheduleQueue does not check if the queue is empty
- [x] Verify database connection after application startup
- [x] Check solution in geant and abilene topo
- [x] Create Constraints/indexes for nodes and realtions
- [x] Create Application from existing implementation
- [x] Fix: Controller does not update /topology/hosts when a host leaves: Current there is no method to know if a host left network or is inactive
- [x] Reset DB on startup
- [x] Use SHA256 hashing for nodeID
    - [ ] Compute Match nodeID with certain order (currently uses order in the set to compute the ID)
- [ ] Add event logging
    - [ ] Event creation
    - [ ] Event processing 
    - [ ] Neo4j transactions
- [ ] Add metrics
    - [ ] Event creation rate
    - [ ] Event processing rate
    - [ ] Queue size
    - [ ] Event processing time
- [ ] Check if indexes are a overhead or improvement
- [ ] Update mininet topo at runtime
- [ ] Check if Host access switch changes are reflected
