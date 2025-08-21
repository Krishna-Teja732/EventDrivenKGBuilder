1. Creating a switch
```sh
curl -v -X "POST" --url "http://localhost:8080/ryu/openflow13/1"
```


2. Creating a flow rule
example 1: 
```sh
curl -v -X "POST" --url "http://localhost:8080/ryu/openflow13/1/1/flowrule" \
     -H 'Content-Type: application/json; charset=utf-8' -d $'{
    "priority": 1,
    "oxm_fields": {
        "in_port": 2,
        "eth_dst": "00:00:00:00:00:02"
    },
    "instructions": [
        {
            "OFPInstructionActions": {
                "actions": [
                    {
                        "OFPActionOutput": {
                            "port": 3,
                            "type": 0
                        }
                    }
                ],
                "type": 4
            }
        }
    ]
}'
```

example 2: 
```sh
curl -v -X "POST" --url "http://localhost:8080/ryu/openflow13/1/1/flowrule" \
     -H 'Content-Type: application/json; charset=utf-8' -d $'{
    "priority": 1,
    "oxm_fields": {
        "in_port": 3,
        "eth_dst": "00:00:00:00:00:02"
    },
    "instructions": [
        {
            "OFPInstructionActions": {
                "actions": [
                    {
                        "OFPActionOutput": {
                            "port": 3,
                            "type": 0
                        }
                    }
                ],
                "type": 4
            }
        }
    ]
}'
```

3. Deleting a flow rule
```sh
curl -v -X "DELETE" --url "http://localhost:8080/ryu/openflow13/1/1/flowrule" \
     -H 'Content-Type: application/json; charset=utf-8' -d $'{
    "priority": 1,
    "oxm_fields": {
        "in_port": 2,
        "eth_dst": "00:00:00:00:00:02"
    },
    "instructions": []
}
```
