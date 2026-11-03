### Event Driven KG update 
- Application that builds a KG for a network 

### Prerequsite
- gradle 

### How to run
- Make sure the SDN controller and mininet is running. Refer: [Ryu-mininet](https://github.com/Krishna-Teja732/ryu-mininet)
- The application uses Neo4j database. Make sure a database is up and running. The neo4j database config is present in the application.properties file 
- Run application 
```sh
./gradlew clean bootJar && nice -n -19 java -jar ./build/libs/kgbuilder-0.0.1-SNAPSHOT.jar 
```

- Run application with flight recorder
TODO: refer jep 520 to trace and time application function calls. https://openjdk.org/jeps/520
```sh
./gradlew clean bootJar && nice -n -19 java -XX:StartFlightRecording:filename=./run/recording.jfr,dumponexit=true -jar ./build/libs/kgbuilder-0.0.1-SNAPSHOT.jar
```

### Check Graph in neo4j
- The graph database can be viewed through neo4j: http://localhost:7474/browser/ 
