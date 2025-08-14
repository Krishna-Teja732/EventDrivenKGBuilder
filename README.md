### Event Driven KG update 
- Application that builds a KG for a network 

### Prerequsite
- gradle 

### How to run
- Make sure the SDN controller and mininet is running. Refer: [Ryu-mininet](https://github.com/Krishna-Teja732/ryu-mininet)
- The application uses Neo4j database. Make sure a database is up and running. The neo4j database config is present in the application.properties file 
- Run application 
```sh
./gradlew bootRun 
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
- [ ] Save only individual nodes neo4jOperations.save() might traverse the entire reachable graph
- [ ] Fetch only the switch and flow table node. Currently fetching a switch, fetches all the reachable nodes
- [ ] Add custom relationID/or create constraints to remove duplicate relations: This could be a version issue ([ref](https://github.com/spring-projects/spring-data-neo4j/issues/2779)) (Related: hasFlowAction will be duplicate if the flow rule exists and is added to switch)
- [ ] Topology update: Add switch to switch links
- [ ] Topology update: Add host to switch links
- [ ] Check of Host access switch change
- [ ] Create queues to add events (Might require a custom priority queue impl)
- [ ] Poll events from queue and process them 

- [ ] Add relation indexes
- [ ] Reset DB on startup
- [ ] Use constraints for node IDs
- [ ] Create Indexes
- [ ] Check if node indexes are a overhead or improvement
- [ ] Verify database connection after application startup

- [ ] Check solution in geant and abilene topo
- [ ] Update mininet topo in runtime
- [ ] Create Application from existing implementation
- [x] Fix: Controller does not update /topology/hosts when a host leaves: Current there is no method to know if a host left network or is inactive
